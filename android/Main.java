package studio.rashal.receipts;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.*;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
public class Main extends Activity {
    WebView web;
    ValueCallback<Uri[]> picker;
    String pdf;
    protected void onCreate(Bundle state){
        super.onCreate(state);
        web=new WebView(this);
        setContentView(web);
        web.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                         insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                String path=r.getUrl().getLastPathSegment();
                if("appassets.androidplatform.net".equals(r.getUrl().getHost()) && path!=null){
                    String type=path.endsWith(".js")?"application/javascript":path.endsWith(".css")?"text/css":"text/html";
                    try{return new WebResourceResponse(type,"UTF-8",getAssets().open(path));}
                    catch(IOException e){}
                }
                return new WebResourceResponse("text/plain","UTF-8",null);
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(picker!=null) picker.onReceiveValue(null);
                picker=cb;
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1);
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(),"Android");
        web.loadUrl("https://appassets.androidplatform.net/index.html");
    }
    public class Bridge {
        @JavascriptInterface public void share(String text){
            runOnUiThread(()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND)
                .setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Share receipt")));
        }
        @JavascriptInterface public void printReceipt(){
            runOnUiThread(()->((PrintManager)getSystemService(PRINT_SERVICE)).print("Receipt",
                web.createPrintDocumentAdapter("Receipt"),new PrintAttributes.Builder().build()));
        }
        @JavascriptInterface public void savePdf(String data){
            runOnUiThread(()->{
                pdf=data;
                startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf")
                    .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Receipt.pdf"),2);
            });
        }
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        Uri uri=result==RESULT_OK && data!=null?data.getData():null;
        if(code==1 && picker!=null){
            picker.onReceiveValue(uri==null?null:new Uri[]{uri});
            picker=null;
        }
        if(code==2){
            if(uri!=null)try(OutputStream stream=getContentResolver().openOutputStream(uri)){
                stream.write(android.util.Base64.decode(pdf,0));
            }catch(Exception error){Toast.makeText(this,"Could not save PDF. Please try again.",Toast.LENGTH_LONG).show();}
            pdf=null;
        }
    }
}
