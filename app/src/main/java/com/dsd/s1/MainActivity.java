package com.dsd.s1;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.dsd.s1.model.SensorConfig;
import com.dsd.s1.model.SensorStatus;
import com.dsd.s1.model.ServiceConfig;
import com.dsd.s1.util.CsvWriter;
import org.json.JSONArray;
import org.json.JSONObject;
import com.dsd.s1.ble.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_BLUETOOTH_PERMISSIONS = 1;
    private static final int REQUEST_ENABLE_BT = 2;

    private TextView logTextView;
    private Button startButton, stopButton, clearButton;
    private ScrollView scrollView;

    private SensorService sensorService;
    private CsvWriter csvWriter;
    private ScheduledExecutorService scheduler;
    private Handler uiHandler;
    private volatile boolean isRunning = false;
    private List<SensorConfig> sensors = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_s1_debug);

        logTextView = findViewById(R.id.logTextView);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);
        clearButton = findViewById(R.id.clearButton);
        scrollView = findViewById(R.id.scrollView);

        uiHandler = new Handler(Looper.getMainLooper());

        startButton.setOnClickListener(v -> startService());
        stopButton.setOnClickListener(v -> stopService());
        clearButton.setOnClickListener(v -> clearLog());

        addLog("工作目录: " + getExternalFilesDir(null).getAbsolutePath());

        checkPermissionsAndLoadSensors();
    }

    private void checkPermissionsAndLoadSensors() {
        List<String> permissions = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.BLUETOOTH_SCAN);
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        if (!permissions.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toArray(new String[0]), REQUEST_BLUETOOTH_PERMISSIONS);
        } else {
            loadSensorsFromJson();
        }
    }

    // 从 getExternalFilesDir 读取 sensors.json
    private void loadSensorsFromJson() {
        sensors.clear();

        File jsonFile = new File(getExternalFilesDir(null), "sensors.json");
        addLog("读取配置: " + jsonFile.getAbsolutePath());

        if (!jsonFile.exists()) {
            addLog("未找到 sensors.json，创建示例文件...");
            createExampleJsonFile(jsonFile);
            return;
        }

        try {
            String json = readFileToString(jsonFile);
            JSONArray array = new JSONArray(json);

            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String deviceAddress = obj.getString("device_address");
                String notifyCharUuid = obj.getString("notify_char_uuid");
                String deviceName = obj.optString("device_name", "WitMotion");

                SensorConfig config = new SensorConfig(deviceAddress, notifyCharUuid);
                config.deviceName = deviceName;
                sensors.add(config);

                addLog("传感器 " + (i+1) + ": " + deviceAddress);
            }

            addLog("成功加载 " + sensors.size() + " 个传感器");

            if (sensors.isEmpty()) {
                addLog("错误: sensors.json 中没有传感器配置");
                return;
            }

            initService();

        } catch (Exception e) {
            addLog("解析 sensors.json 失败: " + e.getMessage());
        }
    }

    // 创建示例配置文件
    private void createExampleJsonFile(File jsonFile) {
        String content = "[\n" +
                "    {\n" +
                "        \"device_address\": \"AA:BB:CC:DD:EE:01\",\n" +
                "        \"notify_char_uuid\": \"0000ffe1-0000-1000-8000-00805f9b34fb\",\n" +
                "        \"device_name\": \"WitMotion-1\"\n" +
                "    },\n" +
                "    {\n" +
                "        \"device_address\": \"AA:BB:CC:DD:EE:02\",\n" +
                "        \"notify_char_uuid\": \"0000ffe1-0000-1000-8000-00805f9b34fb\",\n" +
                "        \"device_name\": \"WitMotion-2\"\n" +
                "    }\n" +
                "]";

        try {
            java.io.FileWriter writer = new java.io.FileWriter(jsonFile);
            writer.write(content);
            writer.close();
            addLog("已创建示例配置: " + jsonFile.getAbsolutePath());
            addLog("请编辑该文件，填入真实的传感器MAC地址");
        } catch (IOException e) {
            addLog("创建示例配置失败: " + e.getMessage());
        }
    }

    // 读取文件内容
    private String readFileToString(File file) throws IOException {
        StringBuilder sb = new StringBuilder();
        InputStream is = new FileInputStream(file);
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        is.close();
        return sb.toString();
    }

    private void initService() {
        if (sensors.isEmpty()) {
            addLog("初始化失败: 没有传感器配置");
            return;
        }

        sensorService = new SensorService(getApplicationContext());
        ServiceConfig serviceConfig = new ServiceConfig();
        sensorService.initialize(sensors, serviceConfig);

        try {
            csvWriter = new CsvWriter(this, "sensor_samples.csv");
            addLog("CSV输出: " + csvWriter.getPath());
        } catch (IOException e) {
            addLog("CSV初始化失败: " + e.getMessage());
        }

        addLog("服务初始化完成");
    }

    private boolean hasBluetoothConnectPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void startService() {
        if (isRunning) {
            addLog("服务已在运行中");
            return;
        }

        if (sensors.isEmpty()) {
            addLog("错误: 没有传感器配置");
            return;
        }

        if (!hasBluetoothConnectPermission()) {
            addLog("缺少蓝牙连接权限");
            checkPermissionsAndLoadSensors();
            return;
        }

        BluetoothAdapter adapter;
        try {
            adapter = BluetoothAdapter.getDefaultAdapter();
        } catch (SecurityException e) {
            addLog("获取蓝牙适配器失败: 权限不足");
            return;
        }

        if (adapter == null) {
            addLog("设备不支持蓝牙");
            return;
        }

        boolean isEnabled;
        try {
            isEnabled = adapter.isEnabled();
        } catch (SecurityException e) {
            addLog("检查蓝牙状态失败: " + e.getMessage());
            return;
        }

        if (!isEnabled) {
            try {
                Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                startActivityForResult(intent, REQUEST_ENABLE_BT);
            } catch (SecurityException e) {
                addLog("无法开启蓝牙: " + e.getMessage());
            }
            return;
        }

        doStartService();
    }

    private void doStartService() {
        isRunning = true;
        sensorService.startSensors();

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            if (!isRunning) return;

            try {
                SensorStatus status = sensorService.getStatus();
                List<com.dsd.s1.model.SensorSample> samples = sensorService.readSamples();

                if (!samples.isEmpty() && csvWriter != null) {
                    csvWriter.writeSamples(samples);
                }

                uiHandler.post(() -> {
                    String error = status.errorMessage != null ? status.errorMessage : "无";
                    addLog(String.format("状态: ok=%s, connected=%d/%d, producing=%d/%d, error=%s, 样本=%d",
                            status.connected,
                            status.connectedSensors, status.totalSensors,
                            status.producingSensors, status.totalSensors,
                            error, samples.size()));
                });
            } catch (Exception e) {
                uiHandler.post(() -> addLog("错误: " + e.getMessage()));
            }
        }, 0, 2, TimeUnit.SECONDS);

        addLog("服务已启动，连接 " + sensors.size() + " 个传感器...");
    }

    private void stopService() {
        if (!isRunning) {
            addLog("服务未运行");
            return;
        }

        isRunning = false;
        if (scheduler != null) {
            scheduler.shutdown();
            scheduler = null;
        }
        if (sensorService != null) {
            sensorService.stopSensors();
        }
        addLog("服务已停止");
    }

    private void addLog(String msg) {
        uiHandler.post(() -> {
            logTextView.append(msg + "\n");
            scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    private void clearLog() {
        logTextView.setText("");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopService();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQUEST_ENABLE_BT && res == RESULT_OK) {
            doStartService();
        } else if (req == REQUEST_ENABLE_BT) {
            addLog("需要开启蓝牙");
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] perms, @NonNull int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQUEST_BLUETOOTH_PERMISSIONS) {
            for (int r : results) {
                if (r != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "需要蓝牙权限", Toast.LENGTH_LONG).show();
                    addLog("权限被拒绝");
                    return;
                }
            }
            loadSensorsFromJson();
        }
    }
}