package org.json;
import java.util.*;
public class JSONArray {
    private final List<Object> list=new ArrayList<>();
    public JSONArray put(Object v){list.add(v);return this;}
    public int length(){return list.size();}
    public JSONObject optJSONObject(int i){Object v=list.get(i);return v instanceof JSONObject?(JSONObject)v:null;}
}
