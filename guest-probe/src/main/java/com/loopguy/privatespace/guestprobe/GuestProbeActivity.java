package com.loopguy.privatespace.guestprobe;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.UUID;

public final class GuestProbeActivity extends Activity {
    private TextView markerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("Private Space data-separation probe");
        title.setTextSize(20);
        layout.addView(title);

        markerView = new TextView(this);
        markerView.setTextSize(15);
        layout.addView(markerView);

        Button regenerate = new Button(this);
        regenerate.setText("Generate a new private marker");
        regenerate.setOnClickListener(v -> writeNewMarker());
        layout.addView(regenerate);

        setContentView(layout);
        ensureMarker();
    }

    private File markerFile() {
        return new File(getFilesDir(), "private-space-probe-id.txt");
    }

    private void ensureMarker() {
        File marker = markerFile();
        if (!marker.exists()) {
            writeNewMarker();
            return;
        }
        readMarker();
    }

    private void writeNewMarker() {
        String value = UUID.randomUUID().toString();
        try (FileWriter writer = new FileWriter(markerFile(), false)) {
            writer.write(value);
        } catch (Exception error) {
            markerView.setText("Could not write private marker: " + error.getMessage());
            return;
        }
        readMarker();
    }

    private void readMarker() {
        try (FileReader reader = new FileReader(markerFile())) {
            StringBuilder value = new StringBuilder();
            char[] buffer = new char[128];
            int count;
            while ((count = reader.read(buffer)) > 0) {
                value.append(buffer, 0, count);
            }
            markerView.setText("Package: " + getPackageName() +
                    "\nPrivate marker: " + value +
                    "\nfilesDir: " + getFilesDir().getAbsolutePath() +
                    "\n\nInstall this APK normally and also import it into the BlackBox prototype. " +
                    "The two copies should retain different markers across relaunches.");
        } catch (Exception error) {
            markerView.setText("Could not read private marker: " + error.getMessage());
        }
    }
}
