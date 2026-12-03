// Bunny Android native-tool schemas for OpenAI Responses API (Apps Script).
// Merge these entries into your deployed backend's existing tools array.
// This file is a contract/template; it does NOT deploy to the remote Apps Script URL.
const BUNNY_NATIVE_TOOL_SCHEMAS = [
  {type:"function",name:"get_network_status",description:"Read active network transport and internet validation state. Does not collect SSID or IP.",parameters:{type:"object",properties:{},additionalProperties:false}},
  {type:"function",name:"set_timer",description:"Open Android Clock timer for user review; user presses Start.",parameters:{type:"object",properties:{duration_seconds:{type:"integer",minimum:1,maximum:86400},label:{type:"string"}},required:["duration_seconds"],additionalProperties:false}},
  {type:"function",name:"create_calendar_event",description:"Open a Calendar event draft; user reviews and saves. begin_time and end_time are Unix epoch milliseconds.",parameters:{type:"object",properties:{title:{type:"string"},begin_time:{type:"integer"},end_time:{type:"integer"},description:{type:"string"}},required:["title","begin_time","end_time"],additionalProperties:false}},
  {type:"function",name:"share_text",description:"Open Android Sharesheet for text; user selects destination and confirms.",parameters:{type:"object",properties:{text:{type:"string"},title:{type:"string"}},required:["text"],additionalProperties:false}},
  {type:"function",name:"open_settings",description:"Open Android settings, optionally a supported category.",parameters:{type:"object",properties:{category:{type:"string",enum:["general","wifi","bluetooth","location","display","sound","battery","apps","date_time","accessibility","security"]}},additionalProperties:false}}
];
// For Chat Completions, wrap each definition in {type:"function",function:{name,description,parameters}}.
// Keep API keys and Apps Script secrets server-side; never commit them here.
