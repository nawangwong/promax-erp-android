package id.my.lgs.erp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScannerActivity extends AppCompatActivity {
 private PreviewView preview; private TextView status; private Camera camera;
 private ExecutorService executor; private BarcodeScanner scanner; private final AtomicBoolean busy = new AtomicBoolean(false);
 private boolean confirmed=false, torch=false;
 @Override public void onCreate(Bundle b){super.onCreate(b); confirmed=getIntent().getBooleanExtra("confirm",false); executor=Executors.newSingleThreadExecutor(); scanner=BarcodeScanning.getClient();
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff101820);
  status=new TextView(this);status.setText("Arahkan kamera ke barcode / QR");status.setTextColor(-1);status.setTextSize(18);status.setPadding(18,20,18,20);root.addView(status);
  preview=new PreviewView(this);root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout buttons=new LinearLayout(this); Button flash=new Button(this);flash.setText("Flash");flash.setOnClickListener(v->{torch=!torch;if(camera!=null)camera.getCameraControl().enableTorch(torch);});buttons.addView(flash,new LinearLayout.LayoutParams(0,-2,1));
  Button close=new Button(this);close.setText("Kembali");close.setOnClickListener(v->finish());buttons.addView(close,new LinearLayout.LayoutParams(0,-2,1));root.addView(buttons);setContentView(root);
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) startCamera();else requestPermissions(new String[]{Manifest.permission.CAMERA},12);
 }
 @Override public void onRequestPermissionsResult(int request,String[] p,int[] g){super.onRequestPermissionsResult(request,p,g);if(request==12 && g.length>0 && g[0]==PackageManager.PERMISSION_GRANTED)startCamera();else {Toast.makeText(this,"Izin kamera diperlukan",Toast.LENGTH_LONG).show();finish();}}
 private void startCamera(){ListenableFuture<ProcessCameraProvider> f=ProcessCameraProvider.getInstance(this);f.addListener(()->{try{ProcessCameraProvider provider=f.get(); Preview p=new Preview.Builder().build();p.setSurfaceProvider(preview.getSurfaceProvider());
 ImageAnalysis a=new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();a.setAnalyzer(executor,image->{if(!busy.compareAndSet(false,true)){image.close();return;} android.media.Image media=image.getImage();if(media==null){busy.set(false);image.close();return;}
 InputImage input=InputImage.fromMediaImage(media,image.getImageInfo().getRotationDegrees());scanner.process(input).addOnSuccessListener(items->{if(!items.isEmpty()){Barcode code=items.get(0);String value=code.getRawValue();if(value!=null&&!value.isEmpty())runOnUiThread(()->found(value));}}).addOnCompleteListener(task->{image.close();busy.set(false);});});
 provider.unbindAll();camera=provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,p,a);
 }catch(Exception e){status.setText("Kamera gagal: "+e.getMessage());}},ContextCompat.getMainExecutor(this));}
 private boolean done=false;private void found(String value){if(done)return;done=true;status.setText(value);((Vibrator)getSystemService(VIBRATOR_SERVICE)).vibrate(VibrationEffect.createOneShot(80,VibrationEffect.DEFAULT_AMPLITUDE));
 if(confirmed){new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Hasil scan").setMessage(value).setPositiveButton("Gunakan",(d,w)->returnValue(value)).setNegativeButton("Scan lagi",(d,w)->{done=false;status.setText("Arahkan kamera ke barcode / QR");}).show();}else returnValue(value);}
 private void returnValue(String value){Intent data=new Intent();data.putExtra("scan",value);setResult(RESULT_OK,data);finish();}
 @Override protected void onDestroy(){super.onDestroy();if(scanner!=null)scanner.close();if(executor!=null)executor.shutdown();}
}
