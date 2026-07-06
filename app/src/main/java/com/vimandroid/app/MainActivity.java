package com.vimandroid.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.AssetManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.concurrent.Semaphore;

public class MainActivity extends Activity {
    private static final String TAG = "VimAndroid";
    
    private Process process;
    private DataOutputStream os;
    private EditText editText;
    private ScrollView scrollView;
    private Thread readerThread;
    private boolean isVimRunning = false;
    private String vimBinaryPath;
    private String vimRuntimePath;
    private String fileToOpen = null;
    
    private static MainActivity instance;
    
    public static MainActivity getInstance() {
        return instance;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instance = this;
        
        setContentView(R.layout.activity_main);
        
        editText = findViewById(R.id.terminal);
        scrollView = findViewById(R.id.scrollView);
        
        // Handle intent to open file
        handleIntent(getIntent());
        
        // Extract and setup vim
        new Thread(() -> {
            try {
                setupVim();
                runVim();
            } catch (Exception e) {
                Log.e(TAG, "Error: " + e.getMessage(), e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            Uri uri = intent.getData();
            if (uri != null) {
                fileToOpen = uri.getPath();
                Log.d(TAG, "Opening file: " + fileToOpen);
            }
        }
    }

    private void setupVim() throws IOException {
        File filesDir = getFilesDir();
        vimBinaryPath = filesDir.getAbsolutePath() + "/vim";
        vimRuntimePath = filesDir.getAbsolutePath() + "/runtime";
        
        // Extract vim binary from assets
        File vimBinary = new File(vimBinaryPath);
        if (!vimBinary.exists()) {
            extractAsset("vim", vimBinaryPath);
            try {
                Runtime.getRuntime().exec("chmod 755 " + vimBinaryPath).waitFor();
            } catch (InterruptedException e) {
                Log.e(TAG, "chmod interrupted: " + e.getMessage());
            }
        }
        
        // Extract runtime from assets
        File runtimeDir = new File(vimRuntimePath);
        if (!runtimeDir.exists() || runtimeDir.list().length == 0) {
            extractRuntime();
        }
    }

    private void extractAsset(String assetName, String destPath) throws IOException {
        InputStream is = getAssets().open(assetName);
        FileOutputStream fos = new FileOutputStream(destPath);
        byte[] buffer = new byte[8192];
        int count;
        while ((count = is.read(buffer)) != -1) {
            fos.write(buffer, 0, count);
        }
        fos.close();
        is.close();
    }

    private void extractRuntime() throws IOException {
        AssetManager am = getAssets();
        String[] files = am.list("");
        File runtimeDir = new File(vimRuntimePath);
        runtimeDir.mkdirs();
        
        for (String file : files) {
            if (file.startsWith("runtime/")) {
                String destFile = file.replace("runtime/", "");
                File outFile = new File(runtimeDir, destFile);
                if (destFile.contains("/")) {
                    outFile.getParentFile().mkdirs();
                }
                try {
                    InputStream is = am.open(file);
                    FileOutputStream fos = new FileOutputStream(outFile);
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = is.read(buffer)) != -1) {
                        fos.write(buffer, 0, count);
                    }
                    fos.close();
                    is.close();
                } catch (IOException e) {
                    Log.w(TAG, "Could not extract: " + file);
                }
            }
        }
    }

    private void runVim() throws Exception {
        runOnUiThread(() -> {
            editText.setText("Starting vim...\n");
        });
        
        ProcessBuilder pb = new ProcessBuilder();
        pb.command(vimBinaryPath, "-u", vimRuntimePath + "/vimrc", 
                   "--cmd", "set runtimepath+=" + vimRuntimePath);
        
        if (fileToOpen != null) {
            pb.command().add(fileToOpen);
        }
        
        pb.environment().put("TERM", "xterm-256color");
        pb.environment().put("VIMRUNTIME", vimRuntimePath);
        pb.environment().put("HOME", getFilesDir().getAbsolutePath());
        pb.environment().put("LD_LIBRARY_PATH", getFilesDir().getAbsolutePath());
        
        pb.redirectErrorStream(true);
        
        process = pb.start();
        os = new DataOutputStream(process.getOutputStream());
        
        isVimRunning = true;
        
        // Start reader thread
        readerThread = new Thread(() -> {
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()));
            try {
                String line;
                StringBuilder sb = new StringBuilder();
                while ((line = reader.readLine()) != null) {
                    final String finalLine = line + "\n";
                    runOnUiThread(() -> {
                        editText.append(finalLine);
                        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
                    });
                }
            } catch (IOException e) {
                Log.e(TAG, "Reader error: " + e.getMessage());
            }
        });
        readerThread.start();
        
        runOnUiThread(() -> {
            editText.setText("");
            editText.setEnabled(true);
            editText.requestFocus();
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (!isVimRunning) return super.onKeyDown(keyCode, event);
        
        char c = (char) event.getUnicodeChar();
        if (c != 0) {
            try {
                os.writeBytes(String.valueOf(c));
                os.flush();
            } catch (IOException e) {
                Log.e(TAG, "Write error: " + e.getMessage());
            }
            return true;
        }
        
        // Handle special keys
        switch (keyCode) {
            case KeyEvent.KEYCODE_DEL:
                sendEscapeSequence("[3~");
                return true;
            case KeyEvent.KEYCODE_ENTER:
                sendString("\n");
                return true;
            case KeyEvent.KEYCODE_BACK:
                sendEscapeSequence("[D");
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                sendEscapeSequence("[C");
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                sendEscapeSequence("[A");
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                sendEscapeSequence("[B");
                return true;
            case KeyEvent.KEYCODE_TAB:
                sendString("\t");
                return true;
            case KeyEvent.KEYCODE_ESCAPE:
                sendEscapeSequence("");
                return true;
        }
        
        return super.onKeyDown(keyCode, event);
    }

    private void sendEscapeSequence(String seq) {
        try {
            os.writeBytes("\033" + seq);
            os.flush();
        } catch (IOException e) {
            Log.e(TAG, "Write error: " + e.getMessage());
        }
    }

    private void sendString(String s) {
        try {
            os.writeBytes(s);
            os.flush();
        } catch (IOException e) {
            Log.e(TAG, "Write error: " + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isVimRunning = false;
        if (process != null) {
            process.destroy();
        }
    }
}
