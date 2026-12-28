package org.emoncms.myapps.barcodescanner;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import org.emoncms.myapps.BaseActivity;
import org.emoncms.myapps.R;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Activity that scans QR codes using CameraX and ZXing Core without requiring legacy
 * Play Services Vision or native libraries.
 */
public final class BarcodeCaptureActivity extends BaseActivity {

    private static final String TAG = "Barcode-reader";

    public static final String EXTRA_BARCODE_VALUE = "BarcodeValue";

    private PreviewView previewView;
    private View topLayout;
    private ExecutorService cameraExecutor;
    private MultiFormatReader barcodeReader;
    private final AtomicBoolean barcodeFound = new AtomicBoolean(false);

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (Boolean.TRUE.equals(isGranted)) {
                    Log.d(TAG, "Camera permission granted - starting CameraX");
                    startCamera();
                } else {
                    Log.e(TAG, "Camera permission denied");
                    new AlertDialog.Builder(this)
                            .setTitle("emoncms Barcode Scanner")
                            .setMessage(R.string.no_camera_permission)
                            .setPositiveButton(R.string.ok, (dialog, id) -> finish())
                            .setOnCancelListener(dialog -> finish())
                            .show();
                }
            });

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.barcode_capture);

        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            Toast.makeText(this, R.string.no_camera_found, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        previewView = findViewById(R.id.previewView);
        topLayout = findViewById(R.id.topLayout);

        ViewCompat.setOnApplyWindowInsetsListener(topLayout, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        cameraExecutor = Executors.newSingleThreadExecutor();
        barcodeReader = createQrCodeReader();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    private MultiFormatReader createQrCodeReader() {
        MultiFormatReader reader = new MultiFormatReader();
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        reader.setHints(hints);
        return reader;
    }

    private void requestCameraPermission() {
        Log.w(TAG, "Camera permission is not granted. Requesting permission");

        if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }

        Snackbar.make(topLayout, R.string.permission_camera_rationale, Snackbar.LENGTH_INDEFINITE)
                .setAction(R.string.ok, view -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA))
                .show();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Unable to start camera provider.", e);
                Toast.makeText(this, R.string.no_camera_found, Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));

        Snackbar.make(topLayout, R.string.barcode_scan_instructions, Snackbar.LENGTH_INDEFINITE)
                .setAction(R.string.ok, v -> {})
                .show();
    }

    private void bindCameraUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        imageAnalysis.setAnalyzer(cameraExecutor, this::analyzeImage);

        try {
            CameraSelector cameraSelector = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                    ? CameraSelector.DEFAULT_BACK_CAMERA
                    : CameraSelector.DEFAULT_FRONT_CAMERA;
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
        } catch (Exception e) {
            Log.e(TAG, "Camera binding failed.", e);
            Toast.makeText(this, R.string.no_camera_found, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void analyzeImage(@NonNull ImageProxy imageProxy) {
        try {
            if (barcodeFound.get()) {
                return;
            }
            ImageProxy.PlaneProxy[] planes = imageProxy.getPlanes();
            if (planes.length == 0) {
                return;
            }

            ImageProxy.PlaneProxy yPlane = planes[0];
            ByteBuffer buffer = yPlane.getBuffer();
            byte[] yBytes = new byte[buffer.remaining()];
            buffer.get(yBytes);

            int width = imageProxy.getWidth();
            int height = imageProxy.getHeight();
            int rowStride = yPlane.getRowStride();

            // Copy row-by-row if rowStride != width so PlanarYUVLuminanceSource receives exact dimensions
            byte[] luminanceData;
            if (rowStride == width) {
                luminanceData = yBytes;
            } else {
                luminanceData = new byte[width * height];
                int destOffset = 0;
                for (int row = 0; row < height; row++) {
                    int srcOffset = row * rowStride;
                    int copyLen = Math.min(width, yBytes.length - srcOffset);
                    if (copyLen <= 0) {
                        break;
                    }
                    System.arraycopy(yBytes, srcOffset, luminanceData, destOffset, copyLen);
                    destOffset += width;
                }
            }

            PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(
                    luminanceData, width, height, 0, 0, width, height, false);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));

            Result result = barcodeReader.decodeWithState(bitmap);
            if (result != null && result.getText() != null && barcodeFound.compareAndSet(false, true)) {
                String scannedText = result.getText();
                runOnUiThread(() -> {
                    Intent data = new Intent();
                    data.putExtra(EXTRA_BARCODE_VALUE, scannedText);
                    setResult(Activity.RESULT_OK, data);
                    finish();
                });
            }
        } catch (NotFoundException ignored) {
            // No QR code in this frame
        } catch (Exception e) {
            Log.d(TAG, "Frame decode error", e);
        } finally {
            barcodeReader.reset();
            imageProxy.close();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}