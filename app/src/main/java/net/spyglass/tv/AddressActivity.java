package net.spyglass.tv;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Asks for the Spyglass address: at first start, and from "Change server". */
public class AddressActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private EditText address;
    private Button connect;
    private TextView message;
    private boolean checking;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.address);
        address = findViewById(R.id.address);
        connect = findViewById(R.id.connect);
        message = findViewById(R.id.message);
        String now = Server.get(this);
        if (state == null && now != null) address.setText(ServerAddress.label(now));
        address.setSelection(address.getText().length());
        address.setOnEditorActionListener((view, action, event) -> {
            boolean done = action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE;
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                && event.getAction() == KeyEvent.ACTION_DOWN;
            if (done || enter) check();
            return done;
        });
        connect.setOnClickListener(view -> check());
    }

    private void check() {
        if (checking) return;
        checking = true;
        connect.setText(R.string.connecting);
        message.setVisibility(View.INVISIBLE);
        String typed = address.getText().toString();
        worker.execute(() -> {
            ServerCheck.Result result = ServerCheck.find(typed);
            runOnUiThread(() -> show(result));
        });
    }

    private void show(ServerCheck.Result result) {
        if (isFinishing() || isDestroyed()) return;
        checking = false;
        connect.setText(R.string.connect);
        if (result.server == null) {
            message.setText(result.error);
            message.setVisibility(View.VISIBLE);
            address.requestFocus();
            return;
        }
        Server.set(this, result.server);
        startActivity(new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
