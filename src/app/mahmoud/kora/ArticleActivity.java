package app.mahmoud.kora;

import android.app.Activity;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Article reader: opens the source page inside the app. */
public class ArticleActivity extends Activity {

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_article);
        String url = getIntent().getStringExtra("url");
        String source = getIntent().getStringExtra("source");
        TextView src = (TextView) findViewById(R.id.source);
        src.setText(source != null && source.length() > 0 ? source : "");
        findViewById(R.id.back).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });

        final ProgressBar bar = (ProgressBar) findViewById(R.id.progress);
        WebView web = (WebView) findViewById(R.id.web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setUserAgentString(Net.UA);
        web.setBackgroundColor(getResources().getColor(R.color.bg));
        web.setWebViewClient(new WebViewClient() {
            public void onPageStarted(WebView v, String u, Bitmap f) {
                bar.setVisibility(View.VISIBLE);
            }

            public void onPageFinished(WebView v, String u) {
                bar.setVisibility(View.GONE);
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        if (url != null) web.loadUrl(url);
    }
}
