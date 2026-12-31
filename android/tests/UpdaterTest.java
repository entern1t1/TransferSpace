package com.xz1.transferspace;
import android.app.Activity;import android.os.Bundle;import android.widget.*;import org.json.*;
public final class UpdaterTest extends Activity{
 int count;void yes(boolean b){if(!b)throw new AssertionError("case "+count);count++;}
 String make(String tag,String name,String url,boolean draft,boolean pre,String page)throws Exception{JSONObject j=new JSONObject().put("tag_name",tag).put("draft",draft).put("prerelease",pre).put("html_url",page).put("body","Test release");JSONArray a=new JSONArray();if(name!=null)a.put(new JSONObject().put("name",name).put("browser_download_url",url).put("state","uploaded"));return j.put("assets",a).toString();}
 String base="https://github.com/entern1t1/TransferSpace/releases/";
 public void onCreate(Bundle s){super.onCreate(s);TextView v=new TextView(this);v.setTextSize(20);setContentView(v);try{
 yes(ReleaseUpdater.compare("v1.0.10","1.0.9")>0);yes(ReleaseUpdater.compare("1.0.0","v1.0.0")==0);yes(ReleaseUpdater.compare("0.12.14","0.13.0")<0);yes(ReleaseUpdater.compare("1.2","1.2.0")==0);yes(ReleaseUpdater.parts("1.0.1-beta")==null);yes(ReleaseUpdater.parts("v1.0.1")==null==false);
 String tag="v1.0.2",name="TransferSpace-Android-1.0.2.apk",url=base+"download/"+tag+"/"+name,page=base+"tag/"+tag;
 ReleaseUpdater.Release r=ReleaseUpdater.parse(make(tag,name,url,false,false,page),"TransferSpace","1.0.1");yes(r!=null&&url.equals(r.url)&&"Test release".equals(r.notes));
 yes(ReleaseUpdater.parse(make(tag,name,url,false,false,page),"TransferSpace","1.0.2")==null);yes(ReleaseUpdater.parse(make(tag,name,url,false,false,page),"TransferSpace","1.0.3")==null);yes(ReleaseUpdater.parse(make(tag,name,url,true,false,page),"TransferSpace","1.0.1")==null);yes(ReleaseUpdater.parse(make(tag,name,url,false,true,page),"TransferSpace","1.0.1")==null);
 yes(page.equals(ReleaseUpdater.parse(make(tag,name,"https://evil.invalid/a.apk",false,false,page),"TransferSpace","1.0.1").url));yes(page.equals(ReleaseUpdater.parse(make(tag,"foo.exe",base+"download/"+tag+"/foo.exe",false,false,page),"TransferSpace","1.0.1").url));
 try{ReleaseUpdater.parse(make(tag,name,url,false,false,"https://evil.invalid"),"TransferSpace","1.0.1");throw new AssertionError();}catch(java.io.IOException e){count++;}
 try{ReleaseUpdater.parse("not JSON","TransferSpace","1.0.1");throw new AssertionError();}catch(JSONException e){count++;}
 yes(ReleaseUpdater.parse(make("v1.0.0",name,url,false,false,page),"TransferSpace","1.0.1")==null);
 v.setText("PASS "+count+" release parser checks");android.util.Log.i("ReleaseUpdaterQA","PASS "+count);
 }catch(Throwable e){v.setText("FAIL "+count+" "+e);android.util.Log.e("ReleaseUpdaterQA","FAILED",e);}}
}
