const JSON_HEADERS = { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" };
const now = () => Math.floor(Date.now() / 1000);
const id = () => crypto.randomUUID();
const json = (data, status=200, headers={}) => new Response(JSON.stringify(data), { status, headers: { ...JSON_HEADERS, ...headers } });
const fail = (message, status=400, headers={}) => json({ error: message }, status, headers);
const pair = (a,b) => a < b ? [a,b] : [b,a];

function corsHeaders(request, env) {
  const origin = request.headers.get("Origin") || "";
  const allowed = (env.ALLOWED_ORIGINS || "").split(",").map(x=>x.trim()).filter(Boolean);
  if (!origin || allowed.includes(origin)) return {
    "access-control-allow-origin": origin || "*",
    "access-control-allow-methods": "GET,POST,PUT,PATCH,DELETE,OPTIONS",
    "access-control-allow-headers": "Authorization,Content-Type",
    "access-control-max-age": "86400",
    "vary": "Origin"
  };
  return {};
}
async function firebaseClaims(token, env) {
  if (!env.FIREBASE_PROJECT_ID) throw new Error("Firebase Auth is not configured");
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Invalid token");
  const decode = s => JSON.parse(atob(s.replace(/-/g,"+").replace(/_/g,"/").padEnd(Math.ceil(s.length/4)*4,"=")));
  const header = decode(parts[0]), claims = decode(parts[1]);
  if (header.alg !== "RS256" || !header.kid) throw new Error("Invalid token header");
  if (claims.aud !== env.FIREBASE_PROJECT_ID || claims.iss !== `https://securetoken.google.com/${env.FIREBASE_PROJECT_ID}`) throw new Error("Invalid token issuer");
  if (!claims.sub || claims.sub.length > 128 || claims.exp <= now() || claims.iat > now()+60 || claims.auth_time > now()+60) throw new Error("Expired or invalid token");
  const jwksUrl = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
  const jwksRes = await fetch(jwksUrl, { cf: { cacheTtl: 3600, cacheEverything: true } });
  if (!jwksRes.ok) throw new Error("Could not verify identity provider");
  const jwks = await jwksRes.json();
  const jwk = jwks.keys.find(k => k.kid === header.kid && k.kty === "RSA");
  if (!jwk) throw new Error("Unknown signing key");
  const key = await crypto.subtle.importKey("jwk", jwk, { name:"RSASSA-PKCS1-v1_5", hash:"SHA-256" }, false, ["verify"]);
  const signature = Uint8Array.from(atob(parts[2].replace(/-/g,"+").replace(/_/g,"/").padEnd(Math.ceil(parts[2].length/4)*4,"=")), c=>c.charCodeAt(0));
  const signed = new TextEncoder().encode(parts[0]+"."+parts[1]);
  if (!await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, signature, signed)) throw new Error("Invalid token signature");
  return claims;
}
async function auth(request, env) {
  const value = request.headers.get("Authorization") || "";
  if (!value.startsWith("Bearer ")) throw new Error("Sign in required");
  const claims = await firebaseClaims(value.slice(7), env);
  const uid = claims.sub;
  let user = await env.DB.prepare("SELECT * FROM users WHERE firebase_uid=?").bind(uid).first();
  if (!user) {
    const userId = id(), stamp = now();
    const email = typeof claims.email === "string" ? claims.email.slice(0,254) : null;
    const name = (claims.name || (email ? email.split("@")[0] : "User")).toString().slice(0,60);
    await env.DB.prepare("INSERT INTO users(id,firebase_uid,email,display_name,created_at,updated_at) VALUES(?,?,?,?,?,?)").bind(userId,uid,email,name,stamp,stamp).run();
    user = await env.DB.prepare("SELECT * FROM users WHERE id=?").bind(userId).first();
  }
  if (user.status !== "active") throw new Error("Account unavailable");
  return user;
}
function base64UrlBytes(bytes) {
 let binary=""; for(const b of bytes) binary+=String.fromCharCode(b);
 return btoa(binary).replace(/=/g,"").replace(/\+/g,"-").replace(/\//g,"_");
}
function base64UrlText(value) { return base64UrlBytes(new TextEncoder().encode(value)); }
function pemBytes(pem) {
 const body=pem.replace(/-----BEGIN PRIVATE KEY-----/g,"").replace(/-----END PRIVATE KEY-----/g,"").replace(/\s/g,"");
 const raw=atob(body); return Uint8Array.from(raw,c=>c.charCodeAt(0));
}
async function fcmAccessToken(env) {
 if(!env.FCM_CLIENT_EMAIL||!env.FCM_PRIVATE_KEY||!env.FCM_PROJECT_ID) return null;
 const issued=now();
 const header=base64UrlText(JSON.stringify({alg:"RS256",typ:"JWT"}));
 const claims=base64UrlText(JSON.stringify({iss:env.FCM_CLIENT_EMAIL,scope:"https://www.googleapis.com/auth/firebase.messaging",aud:"https://oauth2.googleapis.com/token",iat:issued,exp:issued+3600}));
 const input=header+"."+claims;
 const key=await crypto.subtle.importKey("pkcs8",pemBytes(env.FCM_PRIVATE_KEY),{name:"RSASSA-PKCS1-v1_5",hash:"SHA-256"},false,["sign"]);
 const sig=await crypto.subtle.sign("RSASSA-PKCS1-v1_5",key,new TextEncoder().encode(input));
 const assertion=input+"."+base64UrlBytes(new Uint8Array(sig));
 const response=await fetch("https://oauth2.googleapis.com/token",{method:"POST",headers:{"content-type":"application/x-www-form-urlencoded"},body:new URLSearchParams({grant_type:"urn:ietf:params:oauth:grant-type:jwt-bearer",assertion})});
 if(!response.ok) throw new Error("FCM OAuth token request failed");
 return (await response.json()).access_token;
}
async function pushUser(env,userId,data) {
 try {
  const rows=await env.DB.prepare("SELECT push_token,platform FROM devices WHERE user_id=?").bind(userId).all();
  if(!rows.results.length)return;
  const access=await fcmAccessToken(env); if(!access)return;
  await Promise.all(rows.results.map(async device=>{
   const payload={message:{token:device.push_token,data:Object.fromEntries(Object.entries(data).map(([k,v])=>[k,String(v??"")])),android:{priority:"HIGH"}}};
   await fetch("https://fcm.googleapis.com/v1/projects/"+env.FCM_PROJECT_ID+"/messages:send",{method:"POST",headers:{authorization:"Bearer "+access,"content-type":"application/json"},body:JSON.stringify(payload)});
  }));
 } catch(e) { /* push is best-effort; never fail the core API write */ }
}
async function rateLimit(db, key, max=60, seconds=60) {
  const start = Math.floor(now()/seconds)*seconds;
  await db.prepare("INSERT INTO rate_limits(bucket,window_start,hits) VALUES(?,?,1) ON CONFLICT(bucket,window_start) DO UPDATE SET hits=hits+1").bind(key,start).run();
  const row = await db.prepare("SELECT hits FROM rate_limits WHERE bucket=? AND window_start=?").bind(key,start).first();
  return row.hits <= max;
}
function distanceKm(a,b,c,d) {
  const r=Math.PI/180, x=(c-a)*r, y=(d-b)*r;
  const h=Math.sin(x/2)**2+Math.cos(a*r)*Math.cos(c*r)*Math.sin(y/2)**2;
  return 6371*2*Math.asin(Math.min(1,Math.sqrt(h)));
}
async function isFriend(db,a,b) {
  const [lo,hi]=pair(a,b);
  return !!(await db.prepare("SELECT 1 FROM friendships WHERE user_low=? AND user_high=?").bind(lo,hi).first());
}
async function isBlockedEither(db,a,b) {
  return !!(await db.prepare("SELECT 1 FROM blocks WHERE (blocker_id=? AND blocked_id=?) OR (blocker_id=? AND blocked_id=?)").bind(a,b,b,a).first());
}
async function member(db,conversation,user) {
  return !!(await db.prepare("SELECT 1 FROM conversation_members WHERE conversation_id=? AND user_id=?").bind(conversation,user).first());
}
export default {
 async fetch(request, env) {
  const cors=corsHeaders(request,env);
  const bad=(message,status=400)=>fail(message,status,cors);
  const origin=request.headers.get("Origin");
  if(origin && !cors["access-control-allow-origin"]) return bad("Origin not allowed",403);
  if(request.method==="OPTIONS") return new Response(null,{status:204,headers:cors});
  const url=new URL(request.url), path=url.pathname.replace(/\/+$/,"")||"/";
  try {
   if(path==="/health" && request.method==="GET") return json({ok:true,service:"calculator-secret-chat-api",time:now()},200,cors);
   const user=await auth(request,env);
   if(!await rateLimit(env.DB,user.id,120,60)) return bad("Rate limit exceeded",429);
   if(path==="/v1/me" && request.method==="GET") return json({id:user.id,email:user.email,displayName:user.display_name,avatarUrl:user.avatar_url,peerId:user.peer_id},200,cors);
   if(path==="/v1/me" && request.method==="PUT") {
    const body=await request.json(), name=String(body.displayName||user.display_name).trim();
    const peerId=body.peerId===undefined?user.peer_id:String(body.peerId||"");
    if(name.length<2||name.length>60) return bad("Display name must be 2–60 characters");
    if(peerId && !/^calculator-u-[A-Za-z0-9_-]{1,64}$/.test(peerId)) return bad("Invalid peer ID");
    await env.DB.prepare("UPDATE users SET display_name=?,peer_id=?,updated_at=? WHERE id=?").bind(name,peerId||null,now(),user.id).run();
    return json({ok:true},200,cors);
   }
   if(path==="/v1/discovery" && request.method==="GET") {
    const row=await env.DB.prepare("SELECT enabled,radius_km FROM discovery_settings WHERE user_id=?").bind(user.id).first();
    return json({enabled:!!row?.enabled,radiusKm:row?.radius_km||10},200,cors);
   }
   if(path==="/v1/discovery" && request.method==="PUT") {
    const b=await request.json(), enabled=b.enabled===true;
    if(enabled && (!Number.isFinite(b.latitude)||!Number.isFinite(b.longitude)||Math.abs(b.latitude)>90||Math.abs(b.longitude)>180)) return bad("Valid location is required to enable Nearby");
    const radius=Math.max(1,Math.min(50,Number(b.radiusKm)||10)), stamp=now();
    await env.DB.prepare("INSERT INTO discovery_settings(user_id,enabled,latitude,longitude,radius_km,updated_at) VALUES(?,?,?,?,?,?) ON CONFLICT(user_id) DO UPDATE SET enabled=excluded.enabled,latitude=excluded.latitude,longitude=excluded.longitude,radius_km=excluded.radius_km,updated_at=excluded.updated_at").bind(user.id,enabled?1:0,enabled?b.latitude:null,enabled?b.longitude:null,radius,stamp).run();
    return json({ok:true,enabled,radiusKm:radius},200,cors);
   }
   if(path==="/v1/nearby" && request.method==="GET") {
    let radius=Math.max(1,Math.min(50,Number(url.searchParams.get("radiusKm"))||10));
    const me=await env.DB.prepare("SELECT latitude,longitude,radius_km FROM discovery_settings WHERE user_id=? AND enabled=1").bind(user.id).first();
    if(!me) return json({users:[],notice:"Enable Nearby and location sharing first."},200,cors);
    radius=Math.min(radius,me.radius_km);
    const rows=await env.DB.prepare("SELECT u.id,u.display_name,u.avatar_url,u.peer_id,d.latitude,d.longitude FROM discovery_settings d JOIN users u ON u.id=d.user_id WHERE d.enabled=1 AND d.user_id<>? AND u.status='active' AND d.latitude BETWEEN ? AND ? AND d.longitude BETWEEN ? AND ? LIMIT 200").bind(user.id,me.latitude-radius/110,me.latitude+radius/110,me.longitude-radius/(111*Math.max(.1,Math.cos(me.latitude*Math.PI/180))),me.longitude+radius/(111*Math.max(.1,Math.cos(me.latitude*Math.PI/180)))).all();
    const users=[];
    for(const r of rows.results){if(await isBlockedEither(env.DB,user.id,r.id)) continue; const dist=distanceKm(me.latitude,me.longitude,r.latitude,r.longitude); if(dist<=radius) if(r.peer_id) users.push({id:r.id,peerId:r.peer_id,displayName:r.display_name,avatarUrl:r.avatar_url,distanceBand:dist<1?"Within 1 km":dist<5?"1–5 km":dist<10?"5–10 km":"Nearby"});}
    return json({users},200,cors);
   }
   if(path==="/v1/friends/requests" && request.method==="POST") {
    const b=await request.json(), target=String(b.userId||"");
    if(!target||target===user.id) return bad("Invalid recipient");
    if(!await env.DB.prepare("SELECT 1 FROM users WHERE id=? AND status='active'").bind(target).first()) return bad("User not found",404);
    if(await isBlockedEither(env.DB,user.id,target)) return bad("Relationship unavailable",403);
    const [lo,hi]=pair(user.id,target);
    if(await isFriend(env.DB,user.id,target)) return bad("Already friends",409);
    const pending=await env.DB.prepare("SELECT id,sender_id,recipient_id,status FROM friend_requests WHERE (sender_id=? AND recipient_id=?) OR (sender_id=? AND recipient_id=?) ORDER BY updated_at DESC LIMIT 1").bind(user.id,target,target,user.id).first();
    if(pending && pending.status==="pending") return bad("A pending request already exists",409);
    const rid=id(),stamp=now();
    if(pending) await env.DB.prepare("UPDATE friend_requests SET id=?,status='pending',created_at=?,updated_at=? WHERE id=?").bind(rid,stamp,stamp,pending.id).run();
    else await env.DB.prepare("INSERT INTO friend_requests(id,sender_id,recipient_id,status,created_at,updated_at) VALUES(?,?,?,'pending',?,?)").bind(rid,user.id,target,stamp,stamp).run();
    await pushUser(env,target,{type:"friend_request",request_id:rid,sender_name:user.display_name});
    return json({id:rid,status:"pending"},201,cors);
   }
   if(path==="/v1/friends/requests" && request.method==="GET") {
    const rows=await env.DB.prepare("SELECT r.id,r.sender_id,r.recipient_id,r.status,r.created_at,s.display_name sender_name,s.peer_id sender_peer_id,t.display_name recipient_name,t.peer_id recipient_peer_id FROM friend_requests r JOIN users s ON s.id=r.sender_id JOIN users t ON t.id=r.recipient_id WHERE r.status='pending' AND (r.sender_id=? OR r.recipient_id=?) ORDER BY r.created_at DESC LIMIT 100").bind(user.id,user.id).all();
    return json({requests:rows.results},200,cors);
   }
   const respond=path.match(/^\/v1\/friends\/requests\/([\w-]+)\/respond$/);
   if(respond && request.method==="POST") {
    const b=await request.json(), status=b.action==="accept"?"accepted":b.action==="reject"?"rejected":null;
    if(!status) return bad("Action must be accept or reject");
    const req=await env.DB.prepare("SELECT * FROM friend_requests WHERE id=? AND recipient_id=? AND status='pending'").bind(respond[1],user.id).first();
    if(!req) return bad("Request not found",404);
    await env.DB.prepare("UPDATE friend_requests SET status=?,updated_at=? WHERE id=?").bind(status,now(),req.id).run();
    if(status==="accepted"){const [lo,hi]=pair(user.id,req.sender_id);await env.DB.prepare("INSERT OR IGNORE INTO friendships(user_low,user_high,created_at) VALUES(?,?,?)").bind(lo,hi,now()).run();}
    return json({ok:true,status},200,cors);
   }
   const friend=path.match(/^\/v1\/friends\/([\w-]+)$/);
   if(friend && request.method==="DELETE") {
    const target=friend[1],[lo,hi]=pair(user.id,target);
    await env.DB.prepare("DELETE FROM friendships WHERE user_low=? AND user_high=?").bind(lo,hi).run();
    return json({ok:true},200,cors);
   }
   const block=path.match(/^\/v1\/blocks\/([\w-]+)$/);
   if(block && request.method==="POST") {
    const target=block[1]; if(target===user.id)return bad("Cannot block yourself");
    await env.DB.prepare("INSERT OR IGNORE INTO blocks(blocker_id,blocked_id,created_at) VALUES(?,?,?)").bind(user.id,target,now()).run();
    const [lo,hi]=pair(user.id,target);
    await env.DB.prepare("DELETE FROM friendships WHERE user_low=? AND user_high=?").bind(lo,hi).run();
    return json({ok:true},200,cors);
   }
   if(block && request.method==="DELETE") {
    await env.DB.prepare("DELETE FROM blocks WHERE blocker_id=? AND blocked_id=?").bind(user.id,block[1]).run();return json({ok:true},200,cors);
   }
   if(path==="/v1/friends" && request.method==="GET") {
    const rows=await env.DB.prepare("SELECT u.id,u.display_name,u.avatar_url,u.peer_id,f.created_at FROM friendships f JOIN users u ON u.id=CASE WHEN f.user_low=? THEN f.user_high ELSE f.user_low END WHERE f.user_low=? OR f.user_high=? ORDER BY f.created_at DESC").bind(user.id,user.id,user.id).all();
    return json({friends:rows.results},200,cors);
   }
   if(path==="/v1/conversations/direct" && request.method==="POST") {
    const b=await request.json(), target=String(b.userId||"");
    if(!target||!await isFriend(env.DB,user.id,target)||await isBlockedEither(env.DB,user.id,target))return bad("You must be friends to start a chat",403);
    const existing=await env.DB.prepare("SELECT c.id FROM conversations c JOIN conversation_members a ON a.conversation_id=c.id AND a.user_id=? JOIN conversation_members z ON z.conversation_id=c.id AND z.user_id=? WHERE c.kind='direct' LIMIT 1").bind(user.id,target).first();
    if(existing)return json({id:existing.id},200,cors);
    const cid=id(),stamp=now();
    await env.DB.prepare("INSERT INTO conversations(id,kind,created_at,updated_at) VALUES(?,'direct',?,?)").bind(cid,stamp,stamp).run();
    await env.DB.batch([env.DB.prepare("INSERT INTO conversation_members(conversation_id,user_id,joined_at) VALUES(?,?,?)").bind(cid,user.id,stamp),env.DB.prepare("INSERT INTO conversation_members(conversation_id,user_id,joined_at) VALUES(?,?,?)").bind(cid,target,stamp)]);
    return json({id:cid},201,cors);
   }
   if(path==="/v1/conversations" && request.method==="GET") {
    const rows=await env.DB.prepare("SELECT c.id,c.updated_at,cm.archived_at,(SELECT m.created_at FROM messages m WHERE m.conversation_id=c.id AND m.deleted_at IS NULL ORDER BY m.created_at DESC LIMIT 1) last_message_at FROM conversations c JOIN conversation_members cm ON cm.conversation_id=c.id WHERE cm.user_id=? ORDER BY c.updated_at DESC LIMIT 100").bind(user.id).all();
    return json({conversations:rows.results},200,cors);
   }
   const archive=path.match(/^\/v1\/conversations\/([\w-]+)\/archive$/);
   if(archive && request.method==="PATCH") {
    if(!await member(env.DB,archive[1],user.id)) return bad("Conversation not found",404);
    const b=await request.json();
    await env.DB.prepare("UPDATE conversation_members SET archived_at=? WHERE conversation_id=? AND user_id=?").bind(b.archived===true?now():null,archive[1],user.id).run();
    return json({ok:true,archived:b.archived===true},200,cors);
   }
   const msgs=path.match(/^\/v1\/conversations\/([\w-]+)\/messages$/);
   if(msgs && request.method==="GET") {
    if(!await member(env.DB,msgs[1],user.id))return bad("Conversation not found",404);
    const before=Number(url.searchParams.get("before"))||now()+1;
    const rows=await env.DB.prepare("SELECT m.id,m.sender_id,m.ciphertext,m.nonce,m.key_version,m.created_at,m.expires_at,(SELECT MAX(r.seen_at) FROM message_receipts r WHERE r.message_id=m.id AND r.user_id<>?) peer_seen_at FROM messages m WHERE m.conversation_id=? AND m.created_at<? AND m.deleted_at IS NULL AND (m.expires_at IS NULL OR m.expires_at>?) ORDER BY m.created_at DESC LIMIT 50").bind(user.id,msgs[1],before,now()).all();
    return json({messages:rows.results.reverse()},200,cors);
   }
   if(path==="/v1/messages" && request.method==="POST") {
    const b=await request.json(), cid=String(b.conversationId||""), cipher=String(b.ciphertext||""), nonce=String(b.nonce||"");
    if(!await member(env.DB,cid,user.id))return bad("Conversation not found",404);
    if(cipher.length<8||cipher.length>20000||nonce.length<8||nonce.length>256)return bad("Invalid encrypted message");
    const blocked=await env.DB.prepare("SELECT cm.user_id FROM conversation_members cm WHERE cm.conversation_id=? AND cm.user_id<>?").bind(cid,user.id).all();
    for(const m of blocked.results)if(await isBlockedEither(env.DB,user.id,m.user_id))return bad("Messaging unavailable",403);
    const mid=id(),stamp=now(),expiry=Number.isInteger(b.ttlSeconds)?stamp+Math.max(60,Math.min(2592000,b.ttlSeconds)):null;
    await env.DB.prepare("INSERT INTO messages(id,conversation_id,sender_id,ciphertext,nonce,key_version,created_at,expires_at) VALUES(?,?,?,?,?,?,?,?)").bind(mid,cid,user.id,cipher,nonce,Number(b.keyVersion)||1,stamp,expiry).run();
    await env.DB.prepare("UPDATE conversations SET updated_at=? WHERE id=?").bind(stamp,cid).run();
    const recipients=await env.DB.prepare("SELECT user_id FROM conversation_members WHERE conversation_id=? AND user_id<>?").bind(cid,user.id).all();
    for(const recipient of recipients.results) await pushUser(env,recipient.user_id,{type:"message",message_id:mid,conversation_id:cid,sender_name:user.display_name});
    return json({id:mid,createdAt:stamp},201,cors);
   }
   const receipt=path.match(/^\/v1\/messages\/([\w-]+)\/(delivered|seen)$/);
   if(receipt && request.method==="POST") {
    const m=await env.DB.prepare("SELECT conversation_id FROM messages WHERE id=?").bind(receipt[1]).first();
    if(!m||!await member(env.DB,m.conversation_id,user.id))return bad("Message not found",404);
    const col=receipt[2]==="seen"?"seen_at":"delivered_at";
    await env.DB.prepare(`INSERT INTO message_receipts(message_id,user_id,${col}) VALUES(?,?,?) ON CONFLICT(message_id,user_id) DO UPDATE SET ${col}=excluded.${col}`).bind(receipt[1],user.id,now()).run();
    return json({ok:true},200,cors);
   }
   if(path==="/v1/devices" && request.method==="POST") {
    const b=await request.json(),token=String(b.pushToken||""),platform=String(b.platform||"");
    if(!token||token.length>4096||!["android","ios","web"].includes(platform))return bad("Invalid device registration");
    await env.DB.prepare("INSERT INTO devices(id,user_id,platform,push_token,updated_at) VALUES(?,?,?,?,?) ON CONFLICT(user_id,push_token) DO UPDATE SET platform=excluded.platform,updated_at=excluded.updated_at").bind(id(),user.id,platform,token,now()).run();
    return json({ok:true},201,cors);
   }
   if(path==="/v1/calls" && request.method==="POST") {
    const b=await request.json(),cid=String(b.conversationId||""),type=b.type==="video"?"video":b.type==="audio"?"audio":null;
    if(!type||!await member(env.DB,cid,user.id))return bad("Invalid call request");
    const callId=id(),stamp=now();
    await env.DB.prepare("INSERT INTO calls(id,conversation_id,caller_id,call_type,status,created_at,updated_at) VALUES(?,?,?,?,'ringing',?,?)").bind(callId,cid,user.id,type,stamp,stamp).run();
    const recipients=await env.DB.prepare("SELECT user_id FROM conversation_members WHERE conversation_id=? AND user_id<>?").bind(cid,user.id).all();
    for(const recipient of recipients.results) await pushUser(env,recipient.user_id,{type:"call",call_id:callId,conversation_id:cid,call_type:type,caller_name:user.display_name});
    return json({id:callId,status:"ringing"},201,cors);
   }
   const call=path.match(/^\/v1\/calls\/([\w-]+)$/);
   if(call && request.method==="PATCH") {
    const b=await request.json(),status=["accepted","rejected","missed","ended","failed"].includes(b.status)?b.status:null;
    const row=await env.DB.prepare("SELECT * FROM calls WHERE id=?").bind(call[1]).first();
    if(!row||!await member(env.DB,row.conversation_id,user.id))return bad("Call not found",404);
    await env.DB.prepare("UPDATE calls SET status=?,updated_at=? WHERE id=?").bind(status||"failed",now(),row.id).run();
    return json({ok:true,status:status||"failed"},200,cors);
   }
   return bad("Route not found",404);
  } catch(e) {
   const msg=String(e?.message||e);
   const status=/Sign in|token|Firebase Auth|Account unavailable/.test(msg)?401:500;
   return json({error:status===500?"Internal server error":msg},status,cors);
  }
 }
};
