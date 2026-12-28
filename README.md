# Calculator — Chat + Call (version 4.1)

Black and white colour wali chat + call app. Naam Calculator hai. Android APK bhi hai (`Calculator.apk`, package `com.jomy.calculator`, version 4.1).

## 3.2 mein naya (Admin Panel config app par lagegi)

- App khulte hi GitHub repo ki `config.json` padhti hai (Admin Panel ki setting wahi file mein jati hai), phir har 10 second (app khula ho tab, bina refresh setting turant lagti hai) aur app par wapas aane par dobara check karti hai. Internet na ho to pichhli save hui setting chalegi; setting kabhi mili hi na ho to default chalega — app chalu rahega, band nahi hoga.
- **Sach mein lagne wale controls**: App chalu/band, Maintenance screen, Force Update (update screen + yahin se download), `min_version` se purana version rokna, Mode (Normal / Privacy — chat preview chhupa, typing aur Nearby band / App Band / Call Focus — sirf call, message band), Announcement banner, chat/photo/voice note/typing/message delete/Nearby/request band-chalu, call/audio call/video call band-chalu, ring aur vibration band-chalu, secret code aur Restore PIN band-chalu, call ring aur message tone ki awaaz (`call_sound`/`message_tone` mein `snd1`-`snd100`, number, ya `Hard Tone 05` jaisa naam), aur message ki zyada-se-zyada lambai.
- Panel se config badalne ke baad woh `config.json` GitHub repo mein push karni hogi, tabhi phone wali app use padhegi. Panel ke andar setting save karne se akele phone par asar nahi hoga.
- `call_sound`/`message_tone`/`ring_on` mein `null` rakho to user ki apni chuni hui awaaz chalegi; panel se value set kar do to panel wali awaaz lagegi.
- User side par Admin ka koi nishan nahi dikhta — setting chup-chaap lagti hai.

## 3.1 mein naya (Customize Sound, chat secret code)

- **Customize Sound (Settings)**: **100 type ki awaazein** — **Hard (34), Normal (33), Medium (33)**. Pehle chuno **Call ring ke liye** ya **Message tone ke liye**, phir **Suno** daba kar awaaz check karo aur pasand wali par **Set karo** dabao. Call ring aur message tone alag-alag set hoti hain aur chuni hui awaaz yaad rehti hai. Ring awaaz OFF ho to ring aur message tone dono band rahenge.
- **Chat login secret code**: app khulte hi secret code mangta hai. Pehli baar apna code banao (4 se 12 akshar/number, dobara likh kar confirm), phir har baar app khulte hi wahi code dalne par hi chat khulegi. Galat code par chat nahi khulegi; 5 baar galat dala to 30 second rukna padega. Code phone mein **hash (SHA-256 + salt)** bana kar rakha jata hai, asli code kahin save nahi hota.
- **Secret code badalna**: Settings → "Chat ka secret code" mein purana code daal kar naya code set karo. Wahi "Abhi chat lock karo" button bhi hai.
- **Secret code bhool gaye to**: lock screen par "Secret code bhool gaye?" se reset hoga, lekin privacy ke liye reset par is phone ki **saari chat, dost list, call history aur Restore data hamesha ke liye saaf** ho jayega, phir naya code banana padega. Isiliye code yaad rakhna.

## 3.0 mein naya (Restore PIN, auto-delete hata, voice note)

- **Restore PIN**: Restore kholne par PIN mangta hai. Pehli baar apna 4-6 number ka PIN banao, phir har baar Restore kholne par wahi PIN dalne se khulega. Dusri screen par jaate hi ya app background mein jaate hi Restore phir band ho jata hai. PIN phone mein **hash (SHA-256 + salt)** bana kar rakha jata hai, asli PIN kahin save nahi hota. 5 baar galat PIN dala to 30 second rukna padega. PIN badalna ho to Restore khol kar "Restore PIN badlo" dabao (purana PIN lagega).
- **PIN bhool gaye to**: "PIN bhool gaye?" se PIN reset ho jayega, lekin privacy ke liye reset par Restore mein rakhi purani delete hui chat **hamesha ke liye saaf** ho jayegi. Isiliye PIN yaad rakhna.
- **1 minute wala auto-delete hata diya**: message/photo/voice note seen hone par khud delete nahi honge. Message tab tak rahega jab tak tum khud **Delete karo** na dabao. Apna message kabhi bhi delete kar sakte ho, dono taraf se hat-ta hai aur Restore (PIN ke peeche) mein dikhta hai.
- **Voice note**: chat mein **Mic** dabao, bolo, phir **Voice note bhejo** dabao (zyada se zyada 2 minute). Dusri taraf **▶ Suno** button aur kitne second ka hai woh dikhega, dabane par chalega, phir dabane par rukega. Mic permission na mile to saaf message aayega ki Settings se Microphone Allow karo. Voice note bhi delete/Restore mein jata hai, photo ki tarah.
- Sach: voice note ke liye **dono phone par v3.0** chahiye, purana version voice note nahi lega. Kuch phone par dusre phone ke format (mp4/webm) ka voice note play nahi bhi ho sakta hai, tab app saaf bata dega.

## 2.9 mein fix (Update button)
- **Update button dabane se kuch nahi hota tha**, baar-baar APK alag se download karni padti thi. Ab Update dabao → naya version ho to **app ke andar se hi APK download** hota hai (repo ki `Calculator.apk` file se) → download poora hote hi **Android ki install screen khud khul jati hai**. Pehli baar Android "is app ko install karne do" wali permission mang sakta hai: Allow karke wapas aao, install screen khud khul jayegi.
- Sach: **Android khud install nahi karne deta** — aakhir mein ek tap **Install** tumhe dabana padega. Lekin download app ke andar se hi hoga, alag se APK mangna/download karna nahi padega.
- Naya version na ho to saaf message: **"Tumhara version sabse naya hai."**
- `version.json` mein ab APK ka direct URL (`apk`) bhi hai.

## 2.8 mein fix (message dusri side nahi gaya)

- **Asli wajah**: message ki id mein dot hota tha (`Date.now()+'-'+Math.random()`) aur dusri taraf ka safety check dot wali id reject kar deta tha — lekin "pahunch gaya" ack usse pehle bhej diya jata tha. Bhejne wale ko ✓ dikhta tha, dusri taraf message kabhi screen par aata hi nahi tha. Ab nayi id dot-free hai, purani dot wali id bhi accept hoti hai, aur ack tabhi jata hai jab message sach mein save ho jaye.
- **Half-open connection**: khula dikhta hai par jawab nahi deta — 15 second pong na aaye to connection band karke nayi generation wali connection banti hai (bade uid wala bhi ab nayi bana sakta hai).
- **Ack na mile to**: pehle usi connection par, phir nayi connection bana kar dobara bhejna. Phir bhi na jaye to message par **✗ nahi gaya + Dobara bhejo** button. Status hamesha saaf: … bhej raha hai / ✓ pahunch gaya / ✓✓ seen / ✗ nahi gaya.
- **Accept-state mismatch** par message ab chup-chaap nahi girta: block ke alawa har haal mein message liya aur dikhaya jata hai, dost list mein na ho to jod liya jata hai.
- Purana delivered-par-seen-nahi message connection judte hi ek baar dobara jata hai (duplicate dusri taraf rukta hai), taaki purane atke message bhi pahunch jayein.
- Settings mein **Connection check**: dost online hai ya nahi, connection khula hai ya nahi, aakhri jawab kab aaya, dono ka version.

## 2.7 mein fix (audit round 2)

- Dono ka naam same ho to dost ka message apna dikhta tha — ab uid se pehchan hoti hai.
- Restore (vault) mein photo bina check ke lagti thi — security fix, peer ke bheje uid/id bhi validate hote hain.
- Call/Answer button tez-tez dabane par do call ban sakti thi — guard lagaya.
- Delete kiya message queue se wapas aa sakta tha — queue/ack saaf hota hai.
- App background mein ho to message seen gin liya jata tha — ab nahi.
- Android back button se app band ho jata tha — ab pehle drawer/chat/call sambhalta hai.
- Storage bhar jaye to chup-chaap save fail hota tha — ab purani vault photo hata kar try + warning.
- Version compare (2.10 vs 2.9) galat tha, speaker button jhooth bolta tha — dono sach kiye.
- Notification nahi aati jab app band ho — Settings mein saaf likha hai.

## Design (WhatsApp jaisa, look alag)

- **Sidebar**: homepage ke upar-left mein bada **☰** button hai, dabane par bayein se drawer khulta hai — profile naam, Chats / Nearby / Calls / Restore / Settings, Ring ON/OFF, Mic test aur Update button. Neeche wali patti bhi hai.
- **Chats homepage**: doston ki list, upar search, online wala hara... nahi, kaala dot, last message, unread ginti (badge).
- Chat kholne par upar dost ka naam, online/last seen, Call / Video / Block button.

## 2.4 mein fix (do-phone asli test ki video par)

1. **Dono online hote hue bhi "Dost offline hai"** — wajah: dono taraf se alag data connection banne ki race thi; ek taraf jo connection rakhti thi, dusri taraf usi ko band kar deti thi. Ab hamesha ek hi (chhote uid wale ki banayi) connection jeet-ti hai. Saath mein **ping/pong heartbeat** (5 second), atki connection ka khud dobara judna, aur app dobara khulne par purani atki PeerJS ID ka retry.
2. **Call dusri taraf ring hi nahi hoti thi, idhar "chal rahi hai" aa jata tha** — ab pehle data connection se **call invite** jata hai, dusri taraf ring screen + awaaz + vibration aati hai, woh uthaye tabhi media call judti hai. Ring na jaye to caller ko saaf wajah dikhti hai (dost ka app band hai ya purana version hai) aur invite 3 baar try hota hai. "Chal rahi hai" ab sirf awaaz judne ke baad dikhta hai, timer ke saath.
3. **Call screen saaf**: bade play wale gole hataye; naam bada, avatar, timer, neeche Mute/Speaker/Camera badlo/Call kaato. Video sirf video call mein dikhta hai.
4. **Version mismatch warning**: dost purana version chala raha ho to chat mein aur call se pehle saaf warning — dono par same naya version lagao.

## 2.3 mein fix (asli test ki report par)

1. **Message ek taraf atakta tha** — wajah: dono taraf alag-alag data connection ban rahe the; ek band ho jaye to message usi par atka rehta tha. Ab dono taraf **ek hi connection** register hota hai, band wali saaf ho jati hai. Message **queue** mein ruk kar connection khulte hi jata hai, **delivery ack** milta hai (✓ pahunch gaya, ✓✓ seen), ack na mile to **4 second mein dobara** bhejta hai (receiver duplicate rokta hai).
2. **Call kaatne par dusri taraf cut nahi hoti thi** — wajah: hangup ka signal bheja hi nahi jata tha. Ab call kaatne par data connection se **hangup/decline signal** jata hai, dono taraf ring/UI/history band hoti hai. 45 second ring timeout, connection toote to call khud saaf band.

## Kya-kya hai

- **Nearby log**: online log dikhte hain, **Request bhejo**, dusra **Accept** kare tabhi chat shuru. Accept ke bina message/call-signal nahi aata.
- Ek baar join kar liya to **naam aur room code yaad** rehta hai. Room code tum khud banate ho, dost ko batate ho, dono ek hi code daalte hain.
- **Audio/video call**, ring ki awaaz + vibration (Settings se ON/OFF), front/back **camera switch**, camera na mile to awaaz wali call, **Mute/Speaker**.
- Message/photo/voice note seen hone par khud delete **nahi** hote; jab chaaho khud delete karo.
- Apna message **kabhi bhi khud delete** (dono taraf se).
- **Restore (PIN se band)**: delete hui chat kab bheji/seen/delete — detail ke saath, Restore ya permanent delete. Har baar kholne par PIN lagega.
- **Voice note**: Mic se record karke bhejo, dusri taraf Suno button se play hota hai, second bhi dikhte hain.
- **Typing indicator**, **online/last seen**, **Block/Unblock**, **call history**, **Mic test**.
- **Update button**: naya version ho to app ke andar se hi APK download karke Android install screen khol deta hai. Ek tap Install tumhe dabana padega, Android khud install nahi karne deta.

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

## v3.6 — maintenance screen atki dikkat fix
- Maintenance band karne ke baad bhi screen atki reh sakti thi: purani cached setting aur setting fetch fail hone par app wahi purani screen dikhaye rakhti thi, aur "Dobara check karo" dabane par kuch dikhta bhi nahi tha.
- Ab har safal setting check par screen setting se milayi jati hai — maintenance band hote hi screen bina refresh hat jayegi. Gate screen par check har 5 second hota hai.
- "Dobara check karo" ab turant force check karta hai aur button par "Check ho raha hai..." / "Setting nahi mili" dikhata hai.
- 5 minute se purani cached gate setting par app khulte hi nahi atkegi, aur setting 6 baar lagatar na mile (~1 minute) to purani gate setting hata kar app khul jayegi; nayi setting milte hi phir lagegi.

## v3.7 — setting panel copy se seedha
- App har 10 second mein pehle Admin Panel ki public copy se setting seedha padhti hai (getPublicConfig), isliye panel copy mein setting badalte hi app par lag jayegi — beech mein GitHub push ya approval card nahi.
- Panel copy na mile ya jawab galat ho to GitHub repo ki `config.json` backup raasta chalega; dono na mile to purani save setting chalti rahegi, app band nahi hoga.
- Sach: setting **panel ki public copy** mein badalni hai; asal panel aur copy ka data alag hai, asal panel mein badli setting app tak nahi jayegi.

## v3.8 — dono raaston ki setting milakar
- Dikkat ye thi: app pehle panel ki public copy se setting padhti thi, wahan se jawab milte hi GitHub ki `config.json` padhti hi nahi thi. Panel copy aur GitHub ka data alag hai, isliye GitHub par Maintenance ON hone par bhi panel copy ki band setting ke neeche woh dab gaya aur maintenance screen aayi hi nahi.
- Ab app har check mein dono raaste saath-saath padhti hai aur setting milati hai: rok wali setting (Maintenance, App Band, Force Update, `min_version`) kisi ek raaste mein bhi ON ho to lagegi. Aam setting panel copy wali chalegi; ek raasta fail ya galat jawab de to dusra akela chalega, dono na mile to purani save setting chalti rahegi.
- Sach: rok hatane ke liye dono jagah band karna hoga — panel copy mein bhi aur GitHub wali setting mein bhi, warna dusri jagah ki rok lagi rahegi.

## v3.9 — sab fast
- Setting check ab har 5 second (gate screen par har 3 second), aur panel copy + GitHub dono raaste saath padhe jate hain — jo pehle jawab de usi se screen turant ban jati hai, dusra aaye to setting mila li jati hai. Rok wali setting kisi ek mein bhi ON ho to lagegi, pehle jawab se dabegi nahi.
- Screen khulna fast: har render mein poori screen (chat list, saare message photo samet, Restore, Calls, Nearby, 100 sound row) dobara nahi banti — sirf khuli hui screen ka badla hissa banta hai, wahi html ho to DOM chhua hi nahi jata.
- Chat save 200ms mein ek baar hota hai (app band/background ho to turant flush), photo peeche decode hokar async compress hoti hai, voice note ke chunk har second ready rehte hain.
- Call fast: mic/camera aur ring saath-saath chalte hain (pehle mic khulne tak ring rukti thi), accept turant jata hai, invite retry 3.5 second par hota hai. Message ack retry 2.5 second, typing signal 1.2 second par.
- Sach: setting lagne ki speed ab bhi panel/agent aur GitHub CDN par nirbhar hai; app ki taraf se check 5 second ka hai. Do-phone live test baaki hai.

## v4.0 — Update check fix
- Dikkat ye thi: Update dabane par sirf ek koshish hoti thi aur app 6 second mein haar maan leti thi, jabki Java bridge ko connect+read ke 8+8 second milte hain — dheeme net par jawab aane se pehle check fail ho jata tha aur naya version dikhta hi nahi tha. Upar se GitHub CDN kabhi purani cached `version.json` de deta hai.
- Ab Update check 15 second tak rukta hai, 3 baar koshish karta hai, har baar alag cache-bust lagata hai, aur dusra raasta (`refs/heads/main` wala URL) bhi saath padhta hai — dono mein se jo bada version mile wahi sach mana jata hai.
- "Sabse naya hai" wale message mein server par mila version bhi dikhta hai, taaki purani cached file mile to turant pata chale.

## v4.1 — panel ke saare controls app par
- Dikkat ye thi: panel ke bahut se controls (jaise Chat search) app tak jaane wali config mein the hi nahi, aur panel copy ki config mein jo key nahi hoti thi us par panel ka default GitHub wali asli setting ko daba deta tha — isliye setting badalne par app par kuch badalta hi nahi tha.
- Ab `config.json` mein panel ki saari keys hain (48 keys: panel ke raw naam + config naam dono), aur app har key samajhti hai. Dono raaston ki setting milate waqt sirf wahi field panel copy se aati hai jiski key wahan sach mein hai; baaki GitHub config se aati hai. Rok wali setting (Maintenance/App Band/Force Update) kisi ek mein bhi ON ho to lagegi.
- Naye controls jo sach mein lagte hain: Chat search band ho to search box gayab; call ring `call_timeout` second tak; `photo_max_mb` se badi photo roki jati hai; ring/master/message volume aur message vibration; speaker default (APK mein Android speaker sach mein badalta hai); video quality (low/medium/high camera size); background jate hi secret-code lock; chat backup band ho to chat phone mein save nahi hoti aur purana backup saaf ho jata hai, chalu ho to Settings se backup file download bhi hoti hai; beta mode mein upar Beta nishan; auto-delete chalu ho to seen message utni der baad Restore mein chala jata hai (band = kabhi khud delete nahi); screenshot rokna APK mein Android FLAG_SECURE se sach mein rukta hai (browser copy mein screenshot rokna mumkin nahi, sirf text select band hota hai); announcement_on band ho to banner nahi dikhta.
- Sach: panel copy ki `getPublicConfig` config mein ab bhi kuch hi keys aati hain, isliye naye controls GitHub `config.json` se aate hain — sync agent ko saari keys bhejni hongi, warna woh controls phir nahi lagenge. Panel ke jo controls in keys mein hain hi nahi (Dost Registry, activity log jaise panel-only record) unka app par asar nahi hota, kyunki woh app ki setting hain hi nahi.

## 4.1 Android APK completion pass (release candidate)

- Android WebView now has a real file picker for photo attachments and JSON backup selection.
- Chat backup can be exported through Android's system Save dialog and imported by merging contacts, messages, Restore items and call history. Import does not intentionally erase existing local records.
- Native Android bridge now handles speaker routing, the configured screenshot-block flag, and APK downloads through Android Download Manager followed by the system installer. Android may still ask the owner to allow installs from this app and to tap Install.
- Android config/version requests accept cache-busting query parameters while remaining restricted to the allow-listed repository and Admin Worker URLs.
- Package version metadata is aligned with the in-app version (4.1). A distinct calculator/chat adaptive launcher icon is included.

### Remaining limitations (not represented as completed)

- Messages, contacts, Restore data and call history remain device-local; the app does not have a hosted account database or automatic cross-device history sync.
- PeerJS public signaling and STUN-only WebRTC are used. There is no TURN relay, so some carrier/Wi-Fi combinations can prevent calls from connecting.
- Reliable notifications after the app is closed are not implemented.
- The calculator unlock is a disguise/access gate, not end-to-end encryption. Do not use it for highly sensitive communications.
- Real two-device message, photo, audio-call and video-call testing is still required before calling the app production-ready.

