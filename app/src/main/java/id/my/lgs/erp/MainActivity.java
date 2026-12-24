package id.my.lgs.erp;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.webkit.*;
import android.widget.*;
import android.view.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {
private static final String HOME="https://lgs.my.id/rent/backend/v2/login.php";
 private UpdateManager updater; private WebView web; private ValueCallback<Uri[]> upload; private Uri photoUri; private PermissionRequest pendingPermission;
 private boolean confirmScan=false; private static final int PICK=21,SCAN=22,CAMERA_PERMISSION=23;
 @Override public void onCreate(Bundle state){super.onCreate(state);
  getWindow().setFlags(1024,1024); updater=new UpdateManager(this);
  LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);
  LinearLayout toolbar=new LinearLayout(this);
  Button scan=new Button(this);scan.setText("◉ SCAN");scan.setOnClickListener(v->openScanner());toolbar.addView(scan,new LinearLayout.LayoutParams(0,-2,1));
  Button mode=new Button(this);mode.setText("AUTO");mode.setOnClickListener(v->{confirmScan=!confirmScan;mode.setText(confirmScan?"KONFIRMASI":"AUTO");});toolbar.addView(mode,new LinearLayout.LayoutParams(0,-2,1));
  Button reload=new Button(this);reload.setText("↻");reload.setOnClickListener(v->web.reload());toolbar.addView(reload,new LinearLayout.LayoutParams(0,-2,1));Button settings=new Button(this);settings.setText("⚙");settings.setContentDescription("Settings dan Update");settings.setOnClickListener(v->updater.settings());toolbar.addView(settings,new LinearLayout.LayoutParams(0,-2,1));toolbar.setBackgroundColor(0xff0b1738);layout.addView(toolbar);
  web=new WebView(this);layout.addView(web,new LinearLayout.LayoutParams(-1,0,1));FrameLayout shell=new FrameLayout(this);shell.addView(layout);setContentView(shell);
  // Branded loading screen, automatically removed when the ERP page finishes loading.
  FrameLayout splash=new FrameLayout(this);splash.setBackgroundColor(0xff081533);
  ImageView brand=new ImageView(this);brand.setImageResource(id.my.lgs.erp.R.drawable.promax_logo);brand.setScaleType(ImageView.ScaleType.FIT_CENTER);
  FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams((int)(190*getResources().getDisplayMetrics().density),(int)(190*getResources().getDisplayMetrics().density),android.view.Gravity.CENTER);splash.addView(brand,bp);
  shell.addView(splash,new FrameLayout.LayoutParams(-1,-1));
  web.setTag(splash);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);s.setAllowFileAccess(false);
  web.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String url){View splash=(View)web.getTag();if(splash!=null){((android.view.ViewGroup)splash.getParent()).removeView(splash);web.setTag(null);web.setVisibility(View.VISIBLE);}} @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){Uri u=r.getUrl();if("https".equals(u.getScheme())||"http".equals(u.getScheme()))return false;try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception ignored){}return true;}});
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onPermissionRequest(PermissionRequest req){runOnUiThread(()->{if(!"https".equals(req.getOrigin().getScheme())||!"lgs.my.id".equals(req.getOrigin().getHost())){req.deny();return;}
    boolean camera=false;for(String r:req.getResources())if(PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r))camera=true;
    if(!camera){req.deny();return;}if(ContextCompat.checkSelfPermission(MainActivity.this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)req.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else{pendingPermission=req;requestPermissions(new String[]{Manifest.permission.CAMERA},CAMERA_PERMISSION);}
   });}
   @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){if(upload!=null)upload.onReceiveValue(null);upload=cb;photoUri=null;
    Intent files=new Intent(Intent.ACTION_GET_CONTENT);files.addCategory(Intent.CATEGORY_OPENABLE);files.setType("image/*");
    Intent camera=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);try{File dir=new File(getCacheDir(),"photos");dir.mkdirs();File file=File.createTempFile("promax_",".jpg",dir);photoUri=FileProvider.getUriForFile(MainActivity.this,getPackageName()+".provider",file);camera.putExtra(MediaStore.EXTRA_OUTPUT,photoUri);camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);}catch(IOException e){photoUri=null;}
    Intent chooser=Intent.createChooser(files,"Pilih foto atau kamera");if(photoUri!=null&&camera.resolveActivity(getPackageManager())!=null)chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS,new Intent[]{camera});startActivityForResult(chooser,PICK);return true;
   }
  });
  web.setDownloadListener((url,agent,disposition,mime,length)->{if(!url.startsWith("https://lgs.my.id/")){Toast.makeText(this,"Download hanya dari server ERP",Toast.LENGTH_SHORT).show();return;}DownloadManager.Request req=new DownloadManager.Request(Uri.parse(url));req.addRequestHeader("Cookie",CookieManager.getInstance().getCookie(url));req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);req.setDestinationInExternalFilesDir(this,Environment.DIRECTORY_DOWNLOADS,URLUtil.guessFileName(url,disposition,mime));((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);Toast.makeText(this,"Download dimulai",Toast.LENGTH_SHORT).show();});
  web.loadUrl(HOME); updater.check(false);
 }
 private void openScanner(){startActivityForResult(new Intent(this,ScannerActivity.class).putExtra("confirm",confirmScan),SCAN);}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
 if(request==PICK){if(upload!=null){Uri[] value=null;if(result==RESULT_OK){if(data!=null&&data.getData()!=null)value=new Uri[]{data.getData()};else if(photoUri!=null)value=new Uri[]{photoUri};}upload.onReceiveValue(value);upload=null;}photoUri=null;}
 if(request==SCAN&&result==RESULT_OK&&data!=null){String value=data.getStringExtra("scan");if(value!=null){String js="(function(){var e=document.activeElement;if(!e||!('value' in e)){e=document.querySelector('input:not([type=hidden]):not([disabled])');}if(e){e.focus();var setter=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');if(e.tagName==='INPUT'&&setter)setter.set.call(e,"+org.json.JSONObject.quote(value)+");else e.value="+org.json.JSONObject.quote(value)+";e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));e.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',code:'Enter',keyCode:13,which:13,bubbles:true}));}window.dispatchEvent(new CustomEvent('promaxNativeScan',{detail:{value:"+org.json.JSONObject.quote(value)+"}}));})();";web.evaluateJavascript(js,null);Toast.makeText(this,"Scan: "+value,Toast.LENGTH_SHORT).show();}}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==CAMERA_PERMISSION&&pendingPermission!=null){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)pendingPermission.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else pendingPermission.deny();pendingPermission=null;}}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
 @Override protected void onDestroy(){if(upload!=null)upload.onReceiveValue(null);if(pendingPermission!=null)pendingPermission.deny();updater.cleanup();web.destroy();super.onDestroy();}
}
