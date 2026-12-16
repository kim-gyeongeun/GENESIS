package org.json;
import java.util.*;
/** Minimal in-memory fixture for testing ReminderPlan without Android SDK. Not a JSON parser. */
public class JSONObject {
    private final Map<String,Object> m=new HashMap<>();
    public JSONObject put(String k,Object v){m.put(k,v);return this;}
    public JSONObject optJSONObject(String k){Object v=m.get(k);return v instanceof JSONObject?(JSONObject)v:null;}
    public JSONArray optJSONArray(String k){Object v=m.get(k);return v instanceof JSONArray?(JSONArray)v:null;}
    public String optString(String k){Object v=m.get(k);return v==null?"":String.valueOf(v);}
    public boolean optBoolean(String k){return optBoolean(k,false);}
    public boolean optBoolean(String k,boolean fallback){Object v=m.get(k);return v instanceof Boolean?(Boolean)v:fallback;}
    public int optInt(String k,int fallback){Object v=m.get(k);return v instanceof Number?((Number)v).intValue():fallback;}
}
