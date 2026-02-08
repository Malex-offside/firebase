package com.google.appinventor.components.runtime;

import android.app.Activity;
import android.os.AsyncTask;
import android.util.Log;
import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.UsesPermissions;
import com.google.appinventor.components.common.ComponentCategory;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

@DesignerComponent(version = 1,
    description = "Generates a QR code by calling a Firebase Cloud Function with Bulan, Tanggal, Tahun inputs.",
    category = ComponentCategory.EXTENSION,
    nonVisible = true,
    iconName = "images/extension.png")
@SimpleObject(external = true)
@UsesPermissions(permissionNames = "android.permission.INTERNET")
public class FirebaseQRGenerator extends AndroidNonvisibleComponent {

  private static final String LOG_TAG = "FirebaseQRGenerator";
  private String firebaseUrl = "https://your-region-your-project-id.cloudfunctions.net/generateQR"; // Replace with your actual Firebase function URL

  public FirebaseQRGenerator(ComponentContainer container) {
    super(container.$form());
  }

  @DesignerProperty(editorType = PropertyCategory.BEHAVIOR, defaultValue = "")
  @SimpleProperty
  public void FirebaseUrl(String url) {
    firebaseUrl = url;
  }

  @SimpleProperty
  public String FirebaseUrl() {
    return firebaseUrl;
  }

  @SimpleFunction(description = "Generates QR code by calling Firebase with Bulan, Tanggal, Tahun.")
  public void GenerateQR(String bulan, String tanggal, String tahun) {
    new FetchQRTask().execute(bulan, tanggal, tahun);
  }

  @SimpleEvent(description = "Fired when QR is successfully generated, with the base64 image string.")
  public void QRGenerated(String qrImage) {
    EventDispatcher.dispatchEvent(this, "QRGenerated", qrImage);
  }

  @SimpleEvent(description = "Fired on error, with the error message.")
  public void ErrorOccurred(String error) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", error);
  }

  private class FetchQRTask extends AsyncTask<String, Void, String> {
    @Override
    protected String doInBackground(String... params) {
      String bulan = params[0];
      String tanggal = params[1];
      String tahun = params[2];
      try {
        // Build the URL with query params
        String urlString = firebaseUrl + "?bulan=" + bulan + "&tanggal=" + tanggal + "&tahun=" + tahun;
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        int responseCode = conn.getResponseCode();
        if (responseCode == 200) {
          BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
          StringBuilder response = new StringBuilder();
          String line;
          while ((line = in.readLine()) != null) {
            response.append(line);
          }
          in.close();

          // Parse JSON response
          JSONObject json = new JSONObject(response.toString());
          return json.getString("qrImage");
        } else {
          return "Error: HTTP " + responseCode;
        }
      } catch (Exception e) {
        Log.e(LOG_TAG, "Error fetching QR", e);
        return "Error: " + e.getMessage();
      }
    }

    @Override
    protected void onPostExecute(String result) {
      if (result.startsWith("Error:")) {
        ErrorOccurred(result);
      } else {
        QRGenerated(result);
      }
    }
  }
}