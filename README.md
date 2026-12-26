# Calculator — Chat + Call (version 2.3)

Black and white colour wali chat + call app. Naam Calculator hai. Android APK bhi hai (`Calculator.apk`, package `com.jomy.calculator`, version 2.3).

## Design (WhatsApp jaisa, look alag)

- **Sidebar**: Chats / Nearby / Calls / Restore / Settings. Phone par ye neeche ki patti ban jata hai.
- **Chats homepage**: doston ki list, upar search, online wala hara... nahi, kaala dot, last message, unread ginti (badge).
- Chat kholne par upar dost ka naam, online/last seen, Call / Video / Block button.

## 2.3 mein fix (asli test ki report par)

1. **Message ek taraf atakta tha** — wajah: dono taraf alag-alag data connection ban rahe the; ek band ho jaye to message usi par atka rehta tha. Ab dono taraf **ek hi connection** register hota hai, band wali saaf ho jati hai. Message **queue** mein ruk kar connection khulte hi jata hai, **delivery ack** milta hai (✓ pahunch gaya, ✓✓ seen), ack na mile to **4 second mein dobara** bhejta hai (receiver duplicate rokta hai).
2. **Call kaatne par dusri taraf cut nahi hoti thi** — wajah: hangup ka signal bheja hi nahi jata tha. Ab call kaatne par data connection se **hangup/decline signal** jata hai, dono taraf ring/UI/history band hoti hai. 45 second ring timeout, connection toote to call khud saaf band.

## Kya-kya hai

- **Nearby log**: online log dikhte hain, **Request bhejo**, dusra **Accept** kare tabhi chat shuru. Accept ke bina message/call-signal nahi aata.
- Ek baar join kar liya to **naam aur room code yaad** rehta hai. Room code tum khud banate ho, dost ko batate ho, dono ek hi code daalte hain.
- **Audio/video call**, ring ki awaaz + vibration (Settings se ON/OFF), front/back **camera switch**, camera na mile to awaaz wali call, **Mute/Speaker**.
- Message/photo **seen hote hi 60 second countdown**, phir delete. Seen tab ginta hai jab chat khuli ho.
- Apna message **kabhi bhi khud delete** (dono taraf se).
- **Restore**: delete hui chat kab bheji/seen/delete — detail ke saath, Restore ya permanent delete.
- **Typing indicator**, **online/last seen**, **Block/Unblock**, **call history**, **Mic test**.
- **Update button**: naya version check karke update page kholta hai. APK khud install nahi hota, Android permission mangega ("unknown app" par Install anyway).

## Kaise chalaye

1. APK Android phone mein install karo (Android 5+). iPhone par APK nahi chalega.
2. Naam daal kar join karo. Nearby mein dost dikhega, request bhejo; Accept ho to chat/call.
3. Mic/camera permission **Allow** karo, dono phone par alag-alag.
4. Dono taraf app **khula hona chahiye**, tabhi ring/message turant jayega. Message ruk jaye to dost ke app khulte hi pahunch jayega.

## Limitations sach-sach

- Apna backend nahi hai: **PeerJS public signaling**, phir WebRTC peer-to-peer.
- Nearby asli GPS nahi: 12 lobby slot, ek samay par max 12 log.
- **TURN relay nahi hai**, sirf STUN — kuch mobile network par call connect hone ki guarantee nahi.
- History/photo/dost list usi phone ke localStorage mein.
- Update check GitHub repo ki `version.json` se; repo mein files push hone ke baad chalega.
- Do-phone live test har fix ke baad user ke saath confirm hona baaki rehta hai.
