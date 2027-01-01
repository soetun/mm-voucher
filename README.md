# Mobile Master Voucher App — v7.0

Master Soe အတွက် ကိုယ်ပိုင် MikroTik WiFi voucher app ပါ။
**လုံးဝ အခမဲ့၊ ကြော်ငြာ မပါ၊ account မလိုပါ။** PC မလိုဘဲ ဖုန်းတလုံးတည်းနဲ့ အပြီးလုပ်လို့ရပါတယ်။

> **v7.0:** UI အကုန် အသစ်ပြန်ဆွဲထားပါတယ် — professional navy/teal/gold
> design system တစ်ခု၊ screen အားလုံး တူညီတဲ့ card/button/chip ပုံစံ၊
> dark/light နှစ်မျိုးလုံး၊ English leftover ဖြည့်ပြီး၊ duplicate-tap guard၊
> back-button, large-list, Starlink cap စတဲ့ audit fix တွေ ပါပါတယ်။
> v6.28 gateway fix တွေ အတိုင်းပဲ ဆက်ရှိပါတယ်။
>
> **v6.28:** Calendar-validity (MMV2 VAL) code တွေမှာ cumulative
> limit-uptime မထည့်တော့ပါ (0s) — ပထမဝင်ချိန်က သက်တမ်းပဲ တွက်ပါမယ်။
> Code ထုတ်ပြီးတိုင်း gateway ကနေ ပြန်ဖတ်ပြီး username/password/profile/
> server/limit မှန်မမှန် စစ်ပါတယ်။ မမှန်တဲ့ code ကို disable လုပ်ပြီး
> မရောင်းမိအောင် တားပါတယ်။
>
> **v6.6:** Settings > **ဘာသာစကား / Language** မှာ မြန်မာ / English
> ရွေးလို့ရပါပြီ (မူရင်း မြန်မာ၊ ရွေးတာ မှတ်ထားပြီး App ပြန်ပွင့်ပါတယ်၊
> data မပျက်ပါ)။ Portal login page နဲ့ Print ဘောက်ချာကတော့
> မြန်မာလိုပဲ ဆက်ပေါ်ပါမယ်။ Router tab က စာပြတ်တာတွေလည်း ပြင်ထားပါတယ်။
>
> **v6.5:** စာလုံး ပိုကြီးပြီး ဖတ်ရလွယ်အောင် ပြင်ထားပါတယ် (ဖုန်း font
> setting ကြောင့် အရမ်းကြီးသွားမှာ မဟုတ်ပါ)။ Router tab ကို တစ်မျက်နှာ
> ထဲမှာ အကုန်မြင်ရအောင် ချုံ့ထားပြီး အသေးစိတ်ကို ခလုတ်နှိပ်ကြည့်ရပါတယ်။
>
> **v6.4:** UI အသစ် — card အုပ်စုခွဲ၊ Create screen chip ရွေးချယ်မှု၊
> dialog ပုံစံ app နဲ့ တူညီ။ RouterOS boolean (true/false) ဖတ်တာ၊
> WAN interface ရှာတာ၊ portal file အရွယ်အစား (4KiB အောက်) ပြင်ထားပါတယ်။

## App သွင်းနည်း

1. `MobileMaster-Voucher.apk` ကို ဖုန်းထဲ download လုပ်ပြီး နှိပ်သွင်းပါ။
2. "Install unknown apps" တောင်းရင် **Allow / ခွင့်ပြု** နှိပ်ပါ (Play Store က မဟုတ်လို့ တောင်းတာပါ)။
3. "Mobile Master Voucher" app ကို ဖွင့်ပါ။

## ပထမဆုံး တကြိမ်သာ လုပ်ရမယ့်အရာ (အရေးကြီး)

Router မှာ **API မဖွင့်ထားရင်** ဘယ် app ကမှ ချိတ်လို့ မရပါ။

1. ဖုန်းကို router WiFi နဲ့ ချိတ်ပါ။
2. Browser မှာ router IP (ဥပမာ `192.168.88.1` သို့မဟုတ် hotspot IP `10.10.10.1`) ဖွင့်ပြီး login ဝင်ပါ။
3. **IP > Services > api** ကို **Enable** လုပ်ပါ။
4. RouterOS 7.17 နောက်ပိုင်းမှာ Hotspot ပိတ်ထားရင် (device-mode) Terminal မှာ
   `/system/device-mode/update hotspot=yes scheduler=yes` ရိုက်ပြီး
   **၅ မိနစ်အတွင်း power ကြိုးဖြုတ်ပြီး ပြန်တပ်ပါ** (reboot နဲ့ မရပါ)။

> ⚠ **API port 8728 က password ကို plaintext ပို့ပါတယ်။** ဆိုင် LAN ထဲမှာပဲ သုံးပါ။
> Internet / WAN ဘက်ကို **လုံးဝ မဖွင့်ပါနဲ့**။

## Code တစ်ခု = Device တစ်လုံး + သက်တမ်း (v6.2)

- Code အသစ်ကို **ပထမဆုံး login ဝင်တဲ့ device တစ်လုံးတည်း**နဲ့ တွဲထားပါတယ်။
  ပထမဖုန်း logout လုပ်ပြီးလည်း ဒုတိယဖုန်းက အဲဒီ code ကို သုံးလို့ မရပါ။
- **သက်တမ်း (validity) ပလန်** — ပထမဝင်ချိန်ကနေ စတွက်ပြီး **offline အချိန်ပါ ပါပါတယ်**။
  ဥပမာ ၁ ရက် code က ပထမဝင်ပြီး ၂၄ နာရီ ပြည့်တာနဲ့ ပြတ်ပြီး code အသစ် တောင်းပါမယ်။
  Data ကုန်ရင် သက်တမ်းမပြည့်ခင်လည်း ပြတ်နိုင်ပါတယ်။
- **သုံးချိန် (uptime) ပလန်** — ချိတ်ထားတဲ့အချိန်ကိုပဲ တွက်ပါတယ်။ ပလန်ဆောက်တဲ့အခါ ရွေးလို့ရပါတယ်။
- ဒီစနစ်က **code အသစ်တွေကိုပဲ** သက်ရောက်ပြီး code အဟောင်းတွေကို မထိပါ။
- ဖုန်းလဲသွားရင် Voucher စာရင်းမှာ code ကို နှိပ်ပြီး **Device Reset** လုပ်လို့ရပါတယ်
  (သက်တမ်း မပြောင်းပါ)။
- စမ်းချင်ရင် Settings > **Code ၁ခု · Device ၁လုံး + သက်တမ်း** မှာ
  **၃ မိနစ် Test Code** ထုတ်ပြီး ဖုန်း A ရ / ဖုန်း B မရ / ၃ မိနစ်ပြည့်ရင် ပြတ်၊ စစ်လို့ရပါတယ်။
- Router နာရီ မှန်ဖို့ လိုပါတယ် (NTP ဖွင့်ထားပါ)။ နာရီမှားရင် သက်တမ်း မှားနိုင်ပါတယ်။

## App သုံးနည်း

### ၁။ Router ချိတ်ရန်
Router IP၊ Username၊ Password ထည့်ပြီး **"Router ချိတ်စမ်းမယ်"** နှိပ်ပါ။ ✅ ပေါ်ရင် ရပါပြီ။

### ၂။ Voucher ထုတ်ရန်
- Package ရွေးပါ၊ အရေအတွက် ထည့်ပါ (**အများဆုံး ၅၀၀ ခု**)
- **"Voucher ထုတ်မယ်"** နှိပ်ပြီး Print ထုတ်တာ / Share ပို့တာ လုပ်လို့ရပါတယ်။

Customer က WiFi ချိတ်ရင် **Mobile Master နာမည် + Code ထည့်ကွက် တစ်ကွက် + Internet ခလုတ်**ပဲ
ပေါ်တဲ့ login page ကို တွေ့ပါမယ် (ပလန်/ဈေးနှုန်း မပါပါ)။
Code ကို **စာလုံးအသေးနဲ့ ရိုက်လည်း ရပါတယ်**။

### ၃။ ကိုယ်ပိုင် Package ဆောက်ရန်
နာမည်၊ သက်တမ်း (နာရီ/ရက်)၊ ဈေးနှုန်း (ကျပ်)၊ Speed (Mbps)၊ Data (GB) ကို ကိုယ်တိုင် သတ်မှတ်လို့ရပါတယ်။
ဖုန်းထဲ သိမ်းထားပြီး app ပြန်ဖွင့်လည်း မပျောက်ပါ။

အစကပါတဲ့ package များ (ဖျက်လို့ရပါတယ်) —

| Package | သက်တမ်း | Data | ဈေး |
|---|---|---|---|
| 1day | ၁ ရက် | 5 GB | ၃,၀၀၀ ကျပ် |
| 1month | ၃၀ ရက် | 10 GB | ၅,၀၀၀ ကျပ် |
| 2000 | ၁ ရက် | 3 GB | ၂,၀၀၀ ကျပ် |
| 24hr | ၂၄ နာရီ | အကန့်အသတ်မရှိ | ၂,၀၀၀ ကျပ် |
| 2hours | ၂ နာရီ | 1 GB | ၁,၀၀၀ ကျပ် |
| 30days | ၃၀ ရက် | 50 GB | ၄၀,၀၀၀ ကျပ် |
| 3hours | ၃ နာရီ | အကန့်အသတ်မရှိ | ၃,၀၀၀ ကျပ် |

### ၄။ အခုသုံးနေသူများ
Customers စာမျက်နှာမှာ online ဖြစ်နေသူ၊ IP/MAC၊ သုံးချိန်၊ data ကို ကြည့်လို့ရပါတယ်။

## သတိထားရန်

- Router password ကို ဖုန်းထဲမှာ encrypted သိမ်းထားပါတယ်။ ဖုန်းကို သူများကို မပေးပါနဲ့။
- App က ဆိုင် WiFi (router နဲ့ တူ network) ထဲကနေပဲ router ကို ချိတ်လို့ရပါတယ်။
- **Signing key (`debug.keystore`) ကို လျှို့ဝှက်ထားပြီး backup လုပ်ထားပါ။**
  Key ပျောက်ရင် / key အသစ်နဲ့ ဆောက်ရင် APK က app အဟောင်းပေါ် တင်၍မရဘဲ data ပျောက်နိုင်ပါတယ်။
  Keystore ကို GitHub ပေါ် **လုံးဝ မတင်ပါနဲ့**။

## ပြဿနာ ဖြစ်ရင်

- **"Router နဲ့ ချိတ်မရပါ"** — WiFi ချိတ်ထားလား၊ API ဖွင့်ထားလား စစ်ပါ။
- **"Login မအောင်မြင်ပါ"** — Username / Password မှားနေတာပါ။
- **Code ဝင်မရပါ** — code က device တလုံးနဲ့ တွဲပြီးသား ဖြစ်နိုင်ပါတယ် (Device Reset လုပ်ပါ)၊
  ဒါမှမဟုတ် သက်တမ်း/Data ကုန်ပြီးသား ဖြစ်နိုင်ပါတယ်။
- ဘယ်အဆင့်မှာ ရပ်နေလဲ screenshot ပို့ပေးပါ။

## Developer မှတ်ချက်

- Package: `com.mobilemaster.voucher`, minSdk 26, targetSdk 34, version 7.0 (versionCode 136)
- Source: `src/com/mobilemaster/voucher/` — အသေးစိတ်ကို `SOURCE-README.md` ကြည့်ပါ။
- Build: `./build.sh` (JDK 17 + Android SDK လိုပြီး `debug.keystore` မရှိရင် build ရပ်ပါမယ်)
- MikroTik API protocol ကို ကိုယ်တိုင် ရေးထားပါတယ် (port 8728, login အဟောင်း/အသစ် နှစ်မျိုးလုံး ရပါတယ်)။
