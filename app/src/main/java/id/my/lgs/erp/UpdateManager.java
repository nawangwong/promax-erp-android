package id.my.lgs.erp;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import androidx.core.content.FileProvider;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

/** Public GitHub Releases updater. Android always controls final installation consent. */
public final class UpdateManager {
 private final Activity activity;
 private final android.content.SharedPreferences prefs;
 private long downloadId=-1;
 private String assetName;
 private BroadcastReceiver receiver;
 public UpdateManager(Activity a){activity=a;prefs=a.getSharedPreferences("promax_update",0);}
 public void settings(){
  LinearLayout box=new LinearLayout(activity);box.setOrientation(1);box.setPadding(dp(22),dp(12),dp(22),dp(6));
  TextView caption=new TextView(activity);caption.setText("Repository GitHub publik (owner/repo). Contoh: perusahaan/promax-erp-android");box.addView(caption);
  EditText input=new EditText(activity);input.setSingleLine(true);input.setHint("owner/repo");input.setText(prefs.getString("repo","nawangwong/promax-erp-android"));box.addView(input);
  TextView version=new TextView(activity);version.setText("Versi aplikasi: "+BuildConfig.VERSION_NAME+" ("+BuildConfig.VERSION_CODE+")\nUpdate menggunakan GitHub Releases dan memerlukan APK release dengan signing key yang sama.");box.addView(version);
  new AlertDialog.Builder(activity).setTitle("PROMAX ERP | Settings").setView(box)
   .setPositiveButton("Simpan & Cek Update",(d,w)->{String repo=input.getText().toString().trim();if(!repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")){toast("Format harus owner/repo");return;}prefs.edit().putString("repo",repo).apply();check(true);})
   .setNeutralButton("Cek Update",(d,w)->check(true)).setNegativeButton("Tutup",null).show();
 }
 public void check(boolean manual){
  String repo=prefs.getString("repo","nawangwong/promax-erp-android");if(!repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")){if(manual)settings();return;}
  new Thread(()->{
   try{
    URL url=new URL("https://api.github.com/repos/"+repo+"/releases/latest");
    HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setRequestProperty("Accept","application/vnd.github+json");c.setRequestProperty("User-Agent","PROMAX-ERP-Android");
    int status=c.getResponseCode();if(status!=200)throw new IOException("GitHub HTTP "+status+". Pastikan repo publik dan sudah ada Release.");
    ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>1000000)throw new IOException("Metadata terlalu besar");}}
    JSONObject release=new JSONObject(out.toString("UTF-8"));String tag=release.optString("tag_name","");String latest=tag.replaceFirst("^[vV]","");
    JSONArray assets=release.optJSONArray("assets");String apk=null;if(assets!=null)for(int i=0;i<assets.length();i++){JSONObject a=assets.getJSONObject(i);String name=a.optString("name","");if(name.toLowerCase(Locale.ROOT).endsWith(".apk")){apk=a.optString("browser_download_url");break;}}
    final String apkUrl=apk;final boolean newer=compare(latest,BuildConfig.VERSION_NAME)>0;
    activity.runOnUiThread(()->{
     if(!newer){if(manual)toast("Aplikasi sudah versi terbaru: "+BuildConfig.VERSION_NAME);return;}
     if(apkUrl==null||!apkUrl.startsWith("https://github.com/")){toast("Release terbaru tidak memiliki APK valid");return;}
     new AlertDialog.Builder(activity).setTitle("Update PROMAX ERP tersedia")
      .setMessage("Terpasang: "+BuildConfig.VERSION_NAME+"\nTerbaru: "+latest+"\n\nUnduh dan pasang pembaruan dari GitHub?")
      .setPositiveButton("Update Sekarang",(d,w)->download(apkUrl)).setNegativeButton("Nanti",null).show();
    });
   }catch(Exception e){if(manual)activity.runOnUiThread(()->toast("Cek update gagal: "+e.getMessage()));}
  }).start();
 }
 private int compare(String a,String b){String[] x=a.split("\\."),y=b.split("\\.");for(int i=0;i<Math.max(x.length,y.length);i++){int m=part(x,i),n=part(y,i);if(m!=n)return Integer.compare(m,n);}return 0;}
 private int part(String[] a,int i){if(i>=a.length)return 0;try{return Integer.parseInt(a[i].replaceAll("[^0-9].*$",""));}catch(Exception e){return 0;}}
 private void download(String url){
  try{
   assetName="promax-update-"+System.currentTimeMillis()+".apk";
   DownloadManager.Request request=new DownloadManager.Request(Uri.parse(url));request.setTitle("PROMAX ERP Update");request.setDescription("Mengunduh APK dari GitHub Releases");request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
   request.setDestinationInExternalFilesDir(activity,Environment.DIRECTORY_DOWNLOADS,assetName);
   DownloadManager dm=(DownloadManager)activity.getSystemService(Context.DOWNLOAD_SERVICE);downloadId=dm.enqueue(request);
   receiver=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){if(intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1)!=downloadId)return;DownloadManager.Query q=new DownloadManager.Query().setFilterById(downloadId);try(android.database.Cursor cursor=dm.query(q)){if(cursor.moveToFirst()&&cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))==DownloadManager.STATUS_SUCCESSFUL)install();else toast("Download gagal. Coba kembali.");}catch(Exception e){toast("Gagal membaca download");}cleanup();}};
   if(Build.VERSION.SDK_INT>=33)activity.registerReceiver(receiver,new android.content.IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),Context.RECEIVER_NOT_EXPORTED);else activity.registerReceiver(receiver,new android.content.IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
   toast("Mengunduh update...");
  }catch(Exception e){toast("Download gagal: "+e.getMessage());cleanup();}
 }
 private void install(){
  try{
   File file=new File(activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),assetName);
   if(!file.isFile()||file.length()<10000){toast("APK tidak valid");return;}
   if(Build.VERSION.SDK_INT>=26&&!activity.getPackageManager().canRequestPackageInstalls()){
    new AlertDialog.Builder(activity).setTitle("Izin pemasangan APK").setMessage("Izinkan PROMAX ERP memasang aplikasi dari sumber ini di Settings, lalu tekan Cek Update kembali.")
     .setPositiveButton("Buka Settings",(d,w)->activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())))).setNegativeButton("Tutup",null).show();return;
   }
   Uri uri=FileProvider.getUriForFile(activity,activity.getPackageName()+".provider",file);
   Intent intent=new Intent(Intent.ACTION_VIEW);intent.setDataAndType(uri,"application/vnd.android.package-archive");intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);activity.startActivity(intent);
  }catch(Exception e){toast("Installer gagal: "+e.getMessage());}
 }
 public void cleanup(){if(receiver!=null){try{activity.unregisterReceiver(receiver);}catch(Exception ignored){}receiver=null;}}
 private int dp(int n){return (int)(n*activity.getResources().getDisplayMetrics().density+.5f);}
 private void toast(String s){Toast.makeText(activity,s,Toast.LENGTH_LONG).show();}
}
