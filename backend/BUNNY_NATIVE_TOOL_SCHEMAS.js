// Complete native tool contract for Bunny Android's ToolEngine.
// Apps Script must merge these definitions into its existing OpenAI tools array.
// This repository does NOT contain/deploy the live Apps Script; Android code alone
// cannot publish these declarations to the remote backend.
const BUNNY_NATIVE_TOOL_SCHEMAS = [
  {type:"function",name:"market_quote",description:"Fetch a provider quote for one stock/index/crypto symbol. Never claim guaranteed real-time.",parameters:{type:"object",properties:{symbol:{type:"string"},asset_type:{type:"string",enum:["auto","crypto","equity","index"]}},required:["symbol"],additionalProperties:false}},
  {type:"function",name:"get_current_time",description:"Return device local date, time, and timezone.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"open_notification_settings",description:"Open Bunny notification settings; user reviews and changes permission.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"open_app_settings",description:"Open Android system App info for a package; user reviews changes.",parameters:{type:"object",properties:{package_name:{type:"string",pattern:"^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$"}},required:["package_name"],additionalProperties:false}},
  {type:"function",name:"open_settings",description:"Open Android settings category.",parameters:{type:"object",properties:{category:{type:"string",enum:["general","wifi","bluetooth","location","display","sound","battery","apps","date_time","accessibility","security"]}},additionalProperties:false}},
  {type:"function",name:"open_app",description:"Launch an installed app by name/alias.",parameters:{type:"object",properties:{app_name:{type:"string"}},required:["app_name"],additionalProperties:false}},
  {type:"function",name:"set_alarm",description:"Open Android Clock alarm UI for user review.",parameters:{type:"object",properties:{hour:{type:"integer",minimum:0,maximum:23},minute:{type:"integer",minimum:0,maximum:59},label:{type:"string"}},required:["hour","minute"],additionalProperties:false}},
  {type:"function",name:"call_contact",description:"Resolve a contact and open the dialer; does not place a call automatically.",parameters:{type:"object",properties:{name:{type:"string"}},required:["name"],additionalProperties:false}},
  {type:"function",name:"set_volume",description:"Set selected Android audio stream volume 0..100 percent.",parameters:{type:"object",properties:{stream:{type:"string",enum:["music","ring","ringtone","alarm","notification","voice","call"]},level:{type:"integer",minimum:0,maximum:100}},required:["level"],additionalProperties:false}},
  {type:"function",name:"get_battery",description:"Read battery level and charging state.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"get_device_status",description:"Read privacy-minimized device/permission/battery diagnostics.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"get_storage_status",description:"Read app-private storage capacity only.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"get_network_status",description:"Read active network transport and internet validation; no SSID/IP collection.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"set_timer",description:"Open Android Clock timer; user presses Start.",parameters:{type:"object",properties:{duration_seconds:{type:"integer",minimum:1,maximum:86400},label:{type:"string"}},required:["duration_seconds"],additionalProperties:false}},
  {type:"function",name:"create_calendar_event",description:"Open Calendar event draft; begin_time/end_time are Unix epoch milliseconds; user saves.",parameters:{type:"object",properties:{title:{type:"string"},begin_time:{type:"integer"},end_time:{type:"integer"},description:{type:"string"}},required:["title","begin_time","end_time"],additionalProperties:false}},
  {type:"function",name:"share_text",description:"Open Android Sharesheet; user selects app and confirms.",parameters:{type:"object",properties:{text:{type:"string"},title:{type:"string"}},required:["text"],additionalProperties:false}},
  {type:"function",name:"web_search",description:"Open a Google web search for the query.",parameters:{type:"object",properties:{query:{type:"string"}},required:["query"],additionalProperties:false}},
  {type:"function",name:"open_website",description:"Open a valid HTTP(S) website in browser.",parameters:{type:"object",properties:{url:{type:"string"}},required:["url"],additionalProperties:false}},
  {type:"function",name:"search_maps",description:"Open Google Maps directions/search for destination.",parameters:{type:"object",properties:{destination:{type:"string"}},required:["destination"],additionalProperties:false}},
  {type:"function",name:"send_sms",description:"Prepare an SMS composer draft; user reviews and taps Send.",parameters:{type:"object",properties:{recipient:{type:"string"},number:{type:"string"},message:{type:"string"}},required:["message"],additionalProperties:false}},
  {type:"function",name:"whatsapp_message",description:"Open WhatsApp chat with prefilled message; user reviews and taps Send.",parameters:{type:"object",properties:{recipient:{type:"string"},number:{type:"string"},message:{type:"string"}},required:["message"],additionalProperties:false}}
  {type:"function",name:"whatsapp_share_video",description:"Let the user choose a video and open WhatsApp share composer; never sends without user confirmation.",parameters:{type:"object",properties:{caption:{type:"string"}},additionalProperties:false}},\n];
// ToolEngine aliases also accept stock_quote/share_quote/crypto_quote, open_system_settings,
// system_diagnostics/storage_diagnostics/network_diagnostics, create_timer/add_calendar_event,
// share_content/search_web/open_url/navigate/send_message/whatsapp/send_whatsapp/open_whatsapp_chat.
// Responses API uses this flat function format. For Chat Completions wrap each as
// {type:"function",function:{name,description,parameters}}.
// Never commit API keys, phone data, or Apps Script secrets.
