package com.alaataheri.invoicephone;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.Editable;
import android.util.Base64;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.Preview;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.common.sdkinternal.MlKitContext;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ماسح رقم جوال الفاتورة: كاميرا مباشرة، OCR على الجهاز (ML Kit مدمج، دون إنترنت)،
 * تأكيد الرقم بتصويت قراءات، ثم اتصال / واتساب بجملة جاهزة.
 * آخر فاتورة واحدة فقط تُحفظ داخل البرنامج لاستعادتها عند الفتح
 * (اختيار أبو عيشه)، وسجل كل الأرقام المعروضة بشارات أفعالها يُحفظ
 * دائمًا إجباريًا داخل الجهاز فقط حتى 500 قيد، ولا يخرج منه أبدًا.
 */
public class MainActivity extends ComponentActivity {

    private static final int REQ_CAMERA = 1;
    private static final int REQ_CALL = 2;
    private static final String AR_MARKER = "وفي حالة كان الطلب غير مدفوع:";

    private SharedPreferences prefs;
    private String lang = "ar";

    private FrameLayout root;
    private PreviewView previewView;
    private TextView hintView, statusView, diagView;
    private LinearLayout bottomBar;
    private Button flashBtn, galleryBtn, manualBtn, settingsBtn, historyBtn;
    private LinearLayout permissionPanel;
    private TextView permissionText;
    private Button grantBtn;

    private LinearLayout resultPanel, candidatesBox;
    private TextView resultTitle, chooseLabel, waPreviewBubble;
    private TextView compareLabel, digitHint;
    private ImageView numberImage;
    private LinearLayout digitRow;
    private Bitmap resultCrop = null;
    private boolean[] uncertainDigits = new boolean[10];
    private EditText numberEdit;
    private Switch unpaidSwitch;
    private Button callBtn, waBtn, copyBtn, rescanBtn;

    private ScrollView settingsPanel;
    private TextView settingsTitle, waLabel, waPreviewLabel, directDesc;
    private Button langBtn;
    private TextView openModeLabel, openPreviewText;
    private Button openRestoreBtn, openNewScanBtn, clearLastBtn;
    private LinearLayout openPreviewBox, openPreviewDigits;
    private ImageView openPreviewImage;
    private boolean currentResultSaved = false;
    // سجل الأرقام المعروضة: حفظ إجباري دائمًا (طلب أبو عيشه، لا خيار إيقاف)
    private HistoryLog historyLog = new HistoryLog();
    private long currentHistoryId = -1;
    private ScrollView historyPanel;
    private LinearLayout historyBox, historyList;
    private TextView historyTitle, historyEmpty;
    private EditText historySearch;
    private Button historyExportBtn, historyClearBtn;
    // كشف السجل للجلسة فقط في الذاكرة: لا يُحفظ في التفضيلات أبدًا،
    // فيعود مخفيًا عند إغلاق البرنامج وفتحه من جديد. بعد الكشف يظهر زر
    // «السجل» في شريط شاشة الكاميرا ويبقى طوال الجلسة حتى الإغلاق.
    private boolean historyRevealed = false;
    private final RevealTimer revealTimer = new RevealTimer();
    private final Handler revealHandler = new Handler(Looper.getMainLooper());
    private final Runnable revealRunnable = () -> {
        if (revealTimer.shouldFire(android.os.SystemClock.uptimeMillis())) {
            historyRevealed = true;
            if (historyBtn != null) historyBtn.setVisibility(View.VISIBLE);
            vibrate();
            showHistory(true);
        }
    };
    private AlertDialog openDialog = null;
    private EditText waEdit;
    private TextView settingsBubble;
    private Switch directSwitch;
    private LinearLayout settingsBox;
    private Switch diagSwitch;
    private Switch showImageSwitch;
    private LinearLayout imagePreviewBox;
    private Bitmap previewStrip = null;
    private Button testOcrBtn;
    private Button waDefaultBtn;
    private TextView aboutTitle, aboutAppName, aboutVersion, aboutMadeBy;
    private Button telegramBtn, githubBtn;
    private boolean suppressWaSave = false;

    private ActivityResultLauncher<String> galleryLauncher;
    // فحص التحديث الإجباري من GitHub وتصدير/استيراد البيانات (1.1.0)
    private ScrollView updatePanel;
    private LinearLayout updateBox;
    private TextView updateTitle, updateVersion, updateBody, updateNote;
    private Button updateDownloadBtn, updateLaterBtn;
    private boolean updateMandatory = false;
    private String updateDownloadUrl = null;
    private Button checkUpdatesBtn, exportDataBtn, importDataBtn;
    private TextView dataDesc;
    private ActivityResultLauncher<String> exportLauncher;
    private ActivityResultLauncher<String[]> importLauncher;
    private ExecutorService ioExecutor;
    private AlertDialog progressDialog;
    private boolean galleryProcessing = false;
    private List<PhoneExtractor.Candidate> galleryBest = null;
    private boolean galleryOcrOk = false;
    private String galleryLastText = null;
    private String galleryLastError = null;
    private DigitVoter galleryVoter = new DigitVoter();
    private final List<Bitmap> galleryCrops = new ArrayList<>();
    private final List<String> galleryCropReadings = new ArrayList<>();
    private final List<PhoneExtractor.Candidate> galleryAlternatives = new ArrayList<>();

    private Camera camera;
    private boolean torchOn = false;
    private volatile boolean scanning = true;
    private volatile TextRecognizer recognizer;
    private ExecutorService analysisExecutor;
    private long lastFrameAt = 0;
    private long lastEnsureAt = 0;
    private final ConfirmTracker confirmTracker = new ConfirmTracker();
    private final DigitVoter digitVoter = new DigitVoter();
    // قصّات صورة الرقم للقراءات المعلّقة (ذاكرة فقط، تُحرَّر عند الحسم/المسح)
    private final List<Bitmap> pendingCrops = new ArrayList<>();
    private final List<String> pendingCropReadings = new ArrayList<>();
    private int voteExpiryToken = 0;
    // تشخيص ظاهر من الجهاز نفسه (لا يُحفظ شيء)
    private volatile long framesAnalyzed = 0;
    private volatile long frameSeq = 0;
    private volatile String lastOcrSnippet = null;
    private volatile String lastOcrError = null;

    private String t(int key) { return Strings.get(lang, key); }
    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        lang = prefs.getString("lang", "ar");
        historyLog = HistoryLog.deserialize(prefs.getString("history_log", ""));
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        analysisExecutor = Executors.newSingleThreadExecutor();
        ioExecutor = Executors.newSingleThreadExecutor();
        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
                uri -> { if (uri != null) writeExport(uri); });
        importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> { if (uri != null) readImport(uri); });
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(), uri -> {
                    if (uri != null) processGalleryImage(uri);
                });
        // الواجهة أولًا: لا إنشاء لقارئ النص هنا حتى لا ينهار البرنامج قبل ظهوره.
        // يُنشأ الـrecognizer عند الحاجة الفعلية داخل ensureRecognizer بمعالجة خطأ.
        buildUi();
        applyLanguage();
        // رجوع الجوال (زر/إيماءة النظام) يتنقل داخل البرنامج ولا يخرج
        // إلا من شاشة الكاميرا: حوار، ثم إعدادات، ثم نتيجة، ثم خروج.
        // تفعيله الفعلي للإيماءة من enableOnBackInvokedCallback في المانيفست.
        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (updatePanel != null
                                && updatePanel.getVisibility() == View.VISIBLE) {
                            // شاشة التحديث الإجباري لا تُغلق بالرجوع أبدًا،
                            // والاختيارية تُغلق كزر «لاحقًا»
                            if (!updateMandatory) hideUpdatePanel();
                            return;
                        }
                        switch (BackNavigation.decide(
                                openDialog != null && openDialog.isShowing(),
                                historyPanel.getVisibility() == View.VISIBLE,
                                settingsPanel.getVisibility() == View.VISIBLE,
                                resultPanel.getVisibility() == View.VISIBLE)) {
                            case CLOSE_DIALOG:
                                openDialog.dismiss();
                                break;
                            case CLOSE_HISTORY:
                                showHistory(false);
                                break;
                            case CLOSE_SETTINGS:
                                showSettings(false);
                                break;
                            case RESCAN:
                                hideResultAndRescan();
                                break;
                            default:
                                setEnabled(false);
                                getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                });
        restoreLastResultIfWanted();
        showCrashReportIfAny();
        checkForUpdate(false);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionPanel.setVisibility(View.VISIBLE);
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }
    }

    private boolean ocrFailed = false;

    /**
     * إنشاء قارئ النص عند الحاجة فقط. أي فشل (تهيئة ML Kit، تحميل مكتبة أصلية،
     * قياسات الشبكة) يُبقي البرنامج مفتوحًا مع رسالة واضحة، وتبقى خيارات
     * الإدخال اليدوي والمعرض والاتصال/الواتساب تعمل.
     */
    private TextRecognizer ensureRecognizer() {
        if (recognizer != null) return recognizer;
        try {
            // تهيئة صريحة قبل أول getClient (عادةً يقوم بها MlKitInitProvider،
            // وهذه لا تفعل شيئًا إن كانت التهيئة تمت) حتى لا يعتمد المسح على
            // ترتيب بدء الموفّرات وحده.
            MlKitContext.initializeIfNeeded(getApplicationContext());
            recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            ocrFailed = false;
        } catch (Throwable e) {
            recognizer = null;
            lastOcrError = errorText(e);
            updateDiag();
            if (!ocrFailed) {
                ocrFailed = true;
                runOnUiThread(() -> Toast.makeText(this, t(Strings.OCR_FAILED),
                        Toast.LENGTH_LONG).show());
            }
        }
        return recognizer;
    }

    /** عرض تقرير آخر انهيار محفوظ (إن وجد) قابلًا للنسخ/المشاركة، مرة واحدة */
    private void showCrashReportIfAny() {
        try {
            java.io.File f = new java.io.File(getFilesDir(), App.CRASH_FILE);
            if (!f.exists()) return;
            byte[] bytes = new byte[(int) Math.min(f.length(), 64 * 1024)];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int read = in.read(bytes);
                if (read <= 0) { f.delete(); return; }
            }
            // يُحذف فور قراءته حتى لا يعيق الاستخدام الطبيعي ولا يتكرر
            f.delete();
            String report = new String(bytes, java.nio.charset.StandardCharsets.UTF_8).trim();
            if (report.isEmpty()) return;
            TextView body = new TextView(this);
            body.setText(t(Strings.CRASH_HINT) + "\n\n" + report);
            body.setTextSize(12);
            body.setTextColor(Color.WHITE);
            body.setTypeface(Typeface.MONOSPACE);
            body.setTextIsSelectable(true);
            body.setPadding(dp(16), dp(8), dp(16), dp(8));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(body);
            new AlertDialog.Builder(this)
                    .setTitle(t(Strings.CRASH_TITLE))
                    .setView(scroll)
                    .setPositiveButton(t(Strings.COPY_REPORT), (d, w) -> {
                        ClipboardManager cm =
                                (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("crash", report));
                        Toast.makeText(this, t(Strings.COPIED), Toast.LENGTH_SHORT).show();
                    })
                    .setNeutralButton(t(Strings.SHARE), (d, w) -> {
                        try {
                            Intent send = new Intent(Intent.ACTION_SEND);
                            send.setType("text/plain");
                            send.putExtra(Intent.EXTRA_TEXT, report);
                            startActivity(Intent.createChooser(send, t(Strings.SHARE)));
                        } catch (Exception ignored) { }
                    })
                    .setNegativeButton(t(Strings.CLOSE), null)
                    .show();
        } catch (Throwable ignored) {
            // التقرير التشخيصي لا يجب أن يعيق فتح البرنامج أبدًا
        }
    }

    // ---------- بناء الواجهة ----------

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private Button bigButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(17);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setBackground(rounded(bg, 14));
        b.setMinHeight(dp(56));
        return b;
    }

    /** لون نص أسود صريح لحقول التحرير على خلفيات فاتحة (الثيم الداكن يجعلها بيضاء) */
    private void styleEditText(EditText e) {
        e.setTextColor(0xFF212121);
        e.setHintTextColor(0xFF9E9E9E);
        e.setHighlightColor(0xFFB9F6CA);
        if (Build.VERSION.SDK_INT >= 29) {
            GradientDrawable cursor = new GradientDrawable();
            cursor.setColor(0xFF2E7D32);
            cursor.setSize(dp(2), dp(20));
            e.setTextCursorDrawable(cursor);
        }
    }

    private LinearLayout.LayoutParams lp(int w, int h, int weight, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.setMargins(dp(margin), dp(margin), dp(margin), dp(margin));
        return p;
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        previewView = new PreviewView(this);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        root.addView(previewView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        previewView.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP && camera != null) {
                MeteringPoint point = previewView.getMeteringPointFactory()
                        .createPoint(e.getX(), e.getY());
                camera.getCameraControl().startFocusAndMetering(
                        new FocusMeteringAction.Builder(point).build());
            }
            return true;
        });

        root.addView(new FrameOverlay(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        hintView = new TextView(this);
        hintView.setTextColor(Color.WHITE);
        hintView.setTextSize(17);
        hintView.setGravity(Gravity.CENTER);
        hintView.setPadding(dp(16), dp(10), dp(16), dp(10));
        hintView.setBackground(rounded(0xCC000000, 16));
        FrameLayout.LayoutParams hintLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        hintLp.setMargins(dp(16), dp(36), dp(16), 0);
        root.addView(hintView, hintLp);

        statusView = new TextView(this);
        statusView.setTextColor(0xFFB9F6CA);
        statusView.setTextSize(15);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(dp(12), dp(4), dp(12), dp(4));
        statusView.setBackground(rounded(0x99000000, 12));
        FrameLayout.LayoutParams stLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.gravity = Gravity.CENTER_HORIZONTAL;
        stLp.setMargins(dp(12), dp(150), dp(12), 0);
        root.addView(statusView, stLp);

        // سطر تشخيص صغير: عدد الإطارات وآخر نص قرأه OCR أو آخر خطأ
        diagView = new TextView(this);
        diagView.setTextColor(Color.WHITE);
        diagView.setTextSize(12);
        diagView.setTypeface(Typeface.MONOSPACE);
        diagView.setGravity(Gravity.CENTER);
        diagView.setMaxLines(3);
        diagView.setPadding(dp(10), dp(6), dp(10), dp(6));
        diagView.setBackground(rounded(0x99000000, 12));
        FrameLayout.LayoutParams diagLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        diagLp.gravity = Gravity.CENTER_HORIZONTAL;
        diagLp.setMargins(dp(12), dp(196), dp(12), 0);
        root.addView(diagView, diagLp);

        // شريط سفلي: كشاف / معرض / يدوي / إعدادات، وزر «السجل» خامسًا
        // مخفي حتى يُكشف السجل بالضغط المطوّل، ثم يبقى طوال الجلسة.
        LinearLayout bottom = new LinearLayout(this);
        bottomBar = bottom;
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setPadding(dp(6), dp(6), dp(6), dp(14));
        bottom.setBackgroundColor(0xB3000000);
        flashBtn = bigButton("", 0xFF263238, Color.WHITE);
        galleryBtn = bigButton("", 0xFF263238, Color.WHITE);
        manualBtn = bigButton("", 0xFF263238, Color.WHITE);
        settingsBtn = bigButton("", 0xFF263238, Color.WHITE);
        historyBtn = bigButton("", 0xFF263238, Color.WHITE);
        historyBtn.setVisibility(historyRevealed ? View.VISIBLE : View.GONE);
        for (Button b : new Button[]{flashBtn, galleryBtn, manualBtn,
                settingsBtn, historyBtn}) {
            b.setTextSize(14);
            b.setPadding(dp(2), dp(8), dp(2), dp(8));
            b.setMinHeight(dp(60));
        }
        flashBtn.setOnClickListener(v -> toggleTorch());
        galleryBtn.setOnClickListener(v -> pickFromGallery());
        manualBtn.setOnClickListener(v -> showManualDialog());
        settingsBtn.setOnClickListener(v -> showSettings(true));
        historyBtn.setOnClickListener(v -> showHistory(true));
        bottom.addView(flashBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        bottom.addView(galleryBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        bottom.addView(manualBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        bottom.addView(settingsBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        bottom.addView(historyBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        FrameLayout.LayoutParams bottomLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bottomLp.gravity = Gravity.BOTTOM;
        root.addView(bottom, bottomLp);

        // لوحة إذن الكاميرا
        permissionPanel = new LinearLayout(this);
        permissionPanel.setOrientation(LinearLayout.VERTICAL);
        permissionPanel.setGravity(Gravity.CENTER);
        permissionPanel.setPadding(dp(24), dp(24), dp(24), dp(24));
        permissionPanel.setBackground(rounded(0xEE1B1B1B, 18));
        permissionText = new TextView(this);
        permissionText.setTextColor(Color.WHITE);
        permissionText.setTextSize(17);
        permissionText.setGravity(Gravity.CENTER);
        grantBtn = bigButton("", 0xFF2E7D32, Color.WHITE);
        grantBtn.setOnClickListener(v -> ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA}, REQ_CAMERA));
        permissionPanel.addView(permissionText);
        permissionPanel.addView(grantBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8));
        FrameLayout.LayoutParams permLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        permLp.gravity = Gravity.CENTER;
        permLp.setMargins(dp(24), 0, dp(24), 0);
        permissionPanel.setVisibility(View.GONE);
        root.addView(permissionPanel, permLp);

        buildResultPanel();
        buildSettingsPanel();
        buildHistoryPanel();
        buildUpdatePanel();
        applyWindowInsets();
        setContentView(root);
    }

    private void buildResultPanel() {
        resultPanel = new LinearLayout(this);
        resultPanel.setOrientation(LinearLayout.VERTICAL);
        resultPanel.setPadding(dp(16), dp(14), dp(16), dp(16));
        resultPanel.setBackground(rounded(0xFFFAFAFA, 20));

        resultTitle = new TextView(this);
        resultTitle.setTextSize(16);
        resultTitle.setTextColor(0xFF616161);
        resultPanel.addView(resultTitle);

        chooseLabel = new TextView(this);
        chooseLabel.setTextSize(15);
        chooseLabel.setTextColor(0xFF616161);
        resultPanel.addView(chooseLabel);

        candidatesBox = new LinearLayout(this);
        candidatesBox.setOrientation(LinearLayout.VERTICAL);
        resultPanel.addView(candidatesBox);

        compareLabel = new TextView(this);
        compareLabel.setTextSize(14);
        compareLabel.setTextColor(0xFF616161);
        compareLabel.setPadding(0, dp(6), 0, dp(2));
        compareLabel.setVisibility(View.GONE);
        resultPanel.addView(compareLabel);

        // شريط صورة الرقم كما هو في الفاتورة، مكبّرًا للمقارنة بعينه
        numberImage = new ImageView(this);
        numberImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        numberImage.setBackground(rounded(0xFFFFFFFF, 10));
        numberImage.setPadding(dp(6), dp(4), dp(6), dp(4));
        numberImage.setVisibility(View.GONE);
        resultPanel.addView(numberImage, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(76), 0, 2));

        // الرقم خانات منفصلة LTR: الملتبسة 6/8/9 بنفسجي، وغير المؤكدة أحمر
        digitRow = new LinearLayout(this);
        digitRow.setOrientation(LinearLayout.HORIZONTAL);
        digitRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        digitRow.setVisibility(View.GONE);
        resultPanel.addView(digitRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52), 0, 2));

        digitHint = new TextView(this);
        digitHint.setTextSize(13);
        digitHint.setTextColor(0xFF616161);
        digitHint.setGravity(Gravity.CENTER);
        digitHint.setVisibility(View.GONE);
        resultPanel.addView(digitHint);

        numberEdit = new EditText(this);
        numberEdit.setTextSize(26);
        numberEdit.setTypeface(Typeface.DEFAULT_BOLD);
        numberEdit.setGravity(Gravity.CENTER);
        numberEdit.setInputType(InputType.TYPE_CLASS_PHONE);
        numberEdit.setTextDirection(View.TEXT_DIRECTION_LTR);
        styleEditText(numberEdit);
        numberEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                rebuildDigitBoxes();
                persistEditedNumber();
            }
        });
        resultPanel.addView(numberEdit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));

        LinearLayout unpaidRow = new LinearLayout(this);
        unpaidRow.setOrientation(LinearLayout.HORIZONTAL);
        unpaidRow.setGravity(Gravity.CENTER_VERTICAL);
        unpaidSwitch = new Switch(this);
        unpaidSwitch.setTextSize(16);
        unpaidSwitch.setTextColor(0xFF212121);
        unpaidSwitch.setChecked(true);
        unpaidSwitch.setOnCheckedChangeListener((b, checked) -> {
            updateResultPreview();
            if (currentResultSaved) {
                prefs.edit().putBoolean("last_unpaid", checked).apply();
            }
        });
        unpaidRow.addView(unpaidSwitch);
        resultPanel.addView(unpaidRow);

        waPreviewBubble = new TextView(this);
        waPreviewBubble.setTextSize(14);
        waPreviewBubble.setTextColor(0xFF212121);
        waPreviewBubble.setPadding(dp(12), dp(8), dp(12), dp(8));
        waPreviewBubble.setBackground(rounded(0xFFDCF8C6, 12));
        resultPanel.addView(waPreviewBubble, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        LinearLayout row1 = new LinearLayout(this);
        callBtn = bigButton("", 0xFF1565C0, Color.WHITE);
        waBtn = bigButton("", 0xFF25D366, 0xFF06351B);
        callBtn.setOnClickListener(v -> doCall());
        waBtn.setOnClickListener(v -> doWhatsApp());
        row1.addView(callBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        row1.addView(waBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        resultPanel.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        copyBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        rescanBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        copyBtn.setOnClickListener(v -> doCopy());
        rescanBtn.setOnClickListener(v -> hideResultAndRescan());
        row2.addView(copyBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        row2.addView(rescanBtn, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        resultPanel.addView(row2);

        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.gravity = Gravity.BOTTOM;
        rp.setMargins(dp(10), 0, dp(10), dp(10));
        resultPanel.setVisibility(View.GONE);
        root.addView(resultPanel, rp);
    }

    private void buildSettingsPanel() {
        LinearLayout box = new LinearLayout(this);
        settingsBox = box;
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        box.setBackgroundColor(0xFFFAFAFA);

        settingsTitle = new TextView(this);
        settingsTitle.setTextSize(22);
        settingsTitle.setTypeface(Typeface.DEFAULT_BOLD);
        settingsTitle.setTextColor(0xFF212121);
        box.addView(settingsTitle);

        langBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        langBtn.setOnClickListener(v -> showLanguageDialog());
        box.addView(langBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        waLabel = new TextView(this);
        waLabel.setTextSize(16);
        waLabel.setTextColor(0xFF424242);
        box.addView(waLabel);

        waEdit = new EditText(this);
        waEdit.setTextSize(16);
        waEdit.setMinLines(4);
        waEdit.setGravity(Gravity.TOP | Gravity.START);
        waEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        styleEditText(waEdit);
        waEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                settingsBubble.setText(s.toString());
                if (!suppressWaSave) {
                    prefs.edit().putString("wa_message", s.toString()).apply();
                }
            }
        });
        box.addView(waEdit, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));

        waPreviewLabel = new TextView(this);
        waPreviewLabel.setTextSize(14);
        waPreviewLabel.setTextColor(0xFF757575);
        box.addView(waPreviewLabel);

        settingsBubble = new TextView(this);
        settingsBubble.setTextSize(15);
        settingsBubble.setTextColor(0xFF212121);
        settingsBubble.setPadding(dp(12), dp(8), dp(12), dp(8));
        settingsBubble.setBackground(rounded(0xFFDCF8C6, 12));
        box.addView(settingsBubble, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        directSwitch = new Switch(this);
        directSwitch.setTextSize(17);
        directSwitch.setTextColor(0xFF212121);
        directSwitch.setChecked(prefs.getBoolean("direct_call", false));
        directSwitch.setOnCheckedChangeListener((b, checked) -> {
            if (checked && ContextCompat.checkSelfPermission(this,
                    Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.CALL_PHONE}, REQ_CALL);
            } else {
                prefs.edit().putBoolean("direct_call", checked).apply();
            }
        });
        box.addView(directSwitch);

        directDesc = new TextView(this);
        directDesc.setTextSize(13);
        directDesc.setTextColor(0xFF757575);
        box.addView(directDesc);

        waDefaultBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        waDefaultBtn.setOnClickListener(v -> showWhatsAppDefaultDialog());
        box.addView(waDefaultBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        // إظهار صورة الرقم مكبّرة في لوحة النتيجة، مع معاينة حية برقم وهمي
        showImageSwitch = new Switch(this);
        showImageSwitch.setTextSize(17);
        showImageSwitch.setTextColor(0xFF212121);
        showImageSwitch.setChecked(prefs.getBoolean("show_number_image", true));
        showImageSwitch.setPadding(0, dp(12), 0, 0);
        box.addView(showImageSwitch);

        imagePreviewBox = new LinearLayout(this);
        imagePreviewBox.setOrientation(LinearLayout.VERTICAL);
        ImageView previewImage = new ImageView(this);
        previewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewImage.setBackground(rounded(0xFFFFFFFF, 10));
        previewImage.setPadding(dp(6), dp(4), dp(6), dp(4));
        previewStrip = dummyNumberStrip();
        previewImage.setImageBitmap(previewStrip);
        imagePreviewBox.addView(previewImage, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(56), 0, 2));
        LinearLayout previewDigits = new LinearLayout(this);
        previewDigits.setOrientation(LinearLayout.HORIZONTAL);
        previewDigits.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        buildDigitBoxesInto(previewDigits, "0506891234",
                new boolean[]{false, false, false, false, true,
                        false, false, false, false, false}, false);
        imagePreviewBox.addView(previewDigits, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(44), 0, 2));
        box.addView(imagePreviewBox, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        showImageSwitch.setOnCheckedChangeListener((b, checked) -> {
            prefs.edit().putBoolean("show_number_image", checked).apply();
            imagePreviewBox.setAlpha(checked ? 1f : 0.35f);
        });
        imagePreviewBox.setAlpha(showImageSwitch.isChecked() ? 1f : 0.35f);

        // عند فتح البرنامج: استعادة آخر فاتورة (الافتراضي) أو مسح جديد
        // مباشرة، مع معاينة حية برقم وهمي توضح الفرق
        openModeLabel = new TextView(this);
        openModeLabel.setTextSize(17);
        openModeLabel.setTypeface(Typeface.DEFAULT_BOLD);
        openModeLabel.setTextColor(0xFF212121);
        openModeLabel.setPadding(0, dp(14), 0, dp(2));
        box.addView(openModeLabel);

        openRestoreBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        openRestoreBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        openRestoreBtn.setPadding(dp(14), 0, dp(14), 0);
        openRestoreBtn.setOnClickListener(v -> {
            prefs.edit().putString("open_mode", LastResult.MODE_RESTORE).apply();
            updateOpenModeUi();
        });
        box.addView(openRestoreBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));

        openNewScanBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        openNewScanBtn.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        openNewScanBtn.setPadding(dp(14), 0, dp(14), 0);
        openNewScanBtn.setOnClickListener(v -> {
            prefs.edit().putString("open_mode", LastResult.MODE_NEW_SCAN).apply();
            updateOpenModeUi();
        });
        box.addView(openNewScanBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));

        openPreviewBox = new LinearLayout(this);
        openPreviewBox.setOrientation(LinearLayout.VERTICAL);
        openPreviewBox.setPadding(dp(10), dp(8), dp(10), dp(8));
        openPreviewBox.setBackground(rounded(0xFFFFFFFF, 12));
        openPreviewImage = new ImageView(this);
        openPreviewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        openPreviewImage.setImageBitmap(previewStrip);
        openPreviewBox.addView(openPreviewImage, lp(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48), 0, 2));
        openPreviewDigits = new LinearLayout(this);
        openPreviewDigits.setOrientation(LinearLayout.HORIZONTAL);
        openPreviewDigits.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        buildDigitBoxesInto(openPreviewDigits, "0506891234",
                new boolean[10], false);
        openPreviewBox.addView(openPreviewDigits, lp(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 0, 2));
        openPreviewText = new TextView(this);
        openPreviewText.setTextSize(14);
        openPreviewText.setTextColor(0xFF424242);
        openPreviewText.setGravity(Gravity.CENTER);
        openPreviewBox.addView(openPreviewText);
        box.addView(openPreviewBox, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));

        clearLastBtn = bigButton("", 0xFFFFEBEE, 0xFFB71C1C);
        clearLastBtn.setOnClickListener(v -> {
            clearSavedLastResult();
            Toast.makeText(this, t(Strings.LAST_CLEARED),
                    Toast.LENGTH_LONG).show();
        });
        box.addView(clearLastBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        diagSwitch = new Switch(this);
        diagSwitch.setTextSize(17);
        diagSwitch.setTextColor(0xFF212121);
        diagSwitch.setChecked(prefs.getBoolean("diag", false));
        diagSwitch.setOnCheckedChangeListener((b, checked) -> {
            prefs.edit().putBoolean("diag", checked).apply();
            diagView.setVisibility(checked ? View.VISIBLE : View.GONE);
            if (checked) updateDiag();
        });
        diagSwitch.setPadding(0, dp(12), 0, 0);
        box.addView(diagSwitch);

        testOcrBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        testOcrBtn.setOnClickListener(v -> runOcrSelfTest());
        box.addView(testOcrBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        checkUpdatesBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        checkUpdatesBtn.setOnClickListener(v -> checkForUpdate(true));
        box.addView(checkUpdatesBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        dataDesc = new TextView(this);
        dataDesc.setTextSize(13);
        dataDesc.setTextColor(0xFF757575);
        dataDesc.setPadding(0, dp(8), 0, 0);
        box.addView(dataDesc);

        LinearLayout dataRow = new LinearLayout(this);
        dataRow.setOrientation(LinearLayout.HORIZONTAL);
        exportDataBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        importDataBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        exportDataBtn.setOnClickListener(v -> exportLauncher.launch(
                "invoice-phone-scanner-backup.json"));
        importDataBtn.setOnClickListener(v -> importLauncher.launch(
                new String[]{"application/json", "text/plain", "*/*"}));
        dataRow.addView(exportDataBtn, lp(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        dataRow.addView(importDataBtn, lp(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1, 4));
        box.addView(dataRow);

        // قسم «حول» في أسفل الإعدادات: أيقونة واسم وإصدار، صانع البرنامج، وحساباه
        LinearLayout aboutCard = new LinearLayout(this);
        aboutCard.setOrientation(LinearLayout.VERTICAL);
        aboutCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        aboutCard.setBackground(rounded(0xFFFFFFFF, 16));
        box.addView(aboutCard, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        aboutTitle = new TextView(this);
        aboutTitle.setTextSize(17);
        aboutTitle.setTypeface(Typeface.DEFAULT_BOLD);
        aboutTitle.setTextColor(0xFF212121);
        aboutCard.addView(aboutTitle);

        LinearLayout aboutHead = new LinearLayout(this);
        aboutHead.setOrientation(LinearLayout.HORIZONTAL);
        aboutHead.setGravity(Gravity.CENTER_VERTICAL);
        aboutHead.setPadding(0, dp(10), 0, dp(6));
        ImageView aboutIcon = new ImageView(this);
        try {
            aboutIcon.setImageDrawable(getPackageManager().getApplicationIcon(getPackageName()));
        } catch (Exception ignored) { }
        aboutHead.addView(aboutIcon, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout aboutNames = new LinearLayout(this);
        aboutNames.setOrientation(LinearLayout.VERTICAL);
        aboutNames.setPadding(dp(12), 0, dp(12), 0);
        aboutAppName = new TextView(this);
        aboutAppName.setTextSize(17);
        aboutAppName.setTypeface(Typeface.DEFAULT_BOLD);
        aboutAppName.setTextColor(0xFF212121);
        aboutNames.addView(aboutAppName);
        aboutVersion = new TextView(this);
        aboutVersion.setTextSize(13);
        aboutVersion.setTextColor(0xFF757575);
        aboutVersion.setText(appVersionName());
        aboutNames.addView(aboutVersion);
        aboutHead.addView(aboutNames);
        aboutCard.addView(aboutHead);

        aboutMadeBy = new TextView(this);
        aboutMadeBy.setTextSize(15);
        aboutMadeBy.setTextColor(0xFF424242);
        aboutMadeBy.setPadding(0, dp(2), 0, dp(8));
        // ضغط متواصل 3 ثوانٍ على هذا السطر يفتح السجل المخفي، دون أي
        // مؤشر بصري أثناء العدّ. الرفع أو التمرير قبلها يلغي (ScrollView
        // يعترض الحركة فيصل ACTION_CANCEL). لا يمس رابطي الحسابين تحته.
        aboutMadeBy.setClickable(true);
        aboutMadeBy.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    revealTimer.onDown(e.getEventTime(), e.getX(), e.getY());
                    revealHandler.removeCallbacks(revealRunnable);
                    revealHandler.postDelayed(revealRunnable, RevealTimer.HOLD_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    revealTimer.onMove(e.getX(), e.getY(), dp(12));
                    if (!revealTimer.isHolding()) {
                        revealHandler.removeCallbacks(revealRunnable);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    revealTimer.cancel();
                    revealHandler.removeCallbacks(revealRunnable);
                    return true;
                default:
                    return false;
            }
        });
        aboutCard.addView(aboutMadeBy);

        telegramBtn = linkButton("https://t.me/alaataheri");
        aboutCard.addView(telegramBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        githubBtn = linkButton("https://github.com/alaataheri");
        aboutCard.addView(githubBtn, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));

        settingsPanel = new ScrollView(this);
        settingsPanel.addView(box);
        settingsPanel.setBackgroundColor(0xFFFAFAFA);
        settingsPanel.setVisibility(View.GONE);
        root.addView(settingsPanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private String appVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    /** سطر حساب في قسم حول: ضغط يفتح الرابط خارجيًا، وضغط مطوّل ينسخه. */
    private Button linkButton(final String url) {
        Button b = bigButton("", 0xFFECEFF1, 0xFF1565C0);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(this, t(Strings.LINK_OPEN_FAILED), Toast.LENGTH_LONG).show();
            }
        });
        b.setOnLongClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("link", url));
            Toast.makeText(this, t(Strings.LINK_COPIED), Toast.LENGTH_SHORT).show();
            return true;
        });
        return b;
    }

    private void applyLanguage() {
        root.setLayoutDirection(Strings.isRtl(lang)
                ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        hintView.setText(t(Strings.HINT));
        statusView.setText(t(Strings.SEARCHING));
        flashBtn.setText("🔦 " + t(Strings.FLASH));
        galleryBtn.setText(t(Strings.GALLERY));
        manualBtn.setText(t(Strings.MANUAL));
        settingsBtn.setText(t(Strings.SETTINGS));
        historyBtn.setText(t(Strings.HISTORY));
        historyTitle.setText(t(Strings.HISTORY));
        historySearch.setHint(t(Strings.HISTORY_SEARCH));
        historyExportBtn.setText(t(Strings.EXPORT_HISTORY));
        historyClearBtn.setText(t(Strings.CLEAR_HISTORY));
        rebuildHistoryList();
        permissionText.setText(t(Strings.CAM_NEEDED));
        grantBtn.setText(t(Strings.GRANT));
        resultTitle.setText(t(Strings.FOUND));
        chooseLabel.setText(t(Strings.CHOOSE));
        unpaidSwitch.setText(t(Strings.UNPAID_TOGGLE));
        callBtn.setText("📞 " + t(Strings.CALL));
        waBtn.setText(t(Strings.WHATSAPP));
        copyBtn.setText(t(Strings.COPY));
        rescanBtn.setText(t(Strings.SCAN_AGAIN));
        settingsTitle.setText(t(Strings.SETTINGS));
        langBtn.setText(t(Strings.LANGUAGE) + ": "
                + Strings.NAMES[Strings.indexOf(lang)]);
        waLabel.setText(t(Strings.WA_LABEL));
        waPreviewLabel.setText(t(Strings.WA_PREVIEW));
        directSwitch.setText(t(Strings.DIRECT_CALL));
        directDesc.setText(t(Strings.DIRECT_CALL_DESC));
        diagSwitch.setText(t(Strings.DIAG_TOGGLE));
        showImageSwitch.setText(t(Strings.SHOW_NUMBER_IMAGE));
        compareLabel.setText(t(Strings.COMPARE_INVOICE));
        digitHint.setText(t(Strings.UNCERTAIN_DIGIT) + " — "
                + t(Strings.TAP_DIGIT_FIX));
        rebuildDigitBoxes();
        updateWaDefaultBtn();
        testOcrBtn.setText(t(Strings.TEST_OCR));
        diagView.setVisibility(prefs.getBoolean("diag", false)
                ? View.VISIBLE : View.GONE);
        updateDiag();
        openModeLabel.setText(t(Strings.OPEN_MODE));
        clearLastBtn.setText(t(Strings.CLEAR_LAST));
        updateOpenModeUi();
        checkUpdatesBtn.setText(t(Strings.CHECK_UPDATES));
        dataDesc.setText(t(Strings.DATA_DESC));
        exportDataBtn.setText(t(Strings.EXPORT_DATA));
        importDataBtn.setText(t(Strings.IMPORT_DATA));
        updateTitle.setText(t(Strings.UPDATE_AVAILABLE));
        updateDownloadBtn.setText(t(Strings.DOWNLOAD_UPDATE));
        updateLaterBtn.setText(t(Strings.LATER));
        aboutTitle.setText(t(Strings.ABOUT));
        aboutAppName.setText(t(Strings.APP_NAME));
        aboutMadeBy.setText(t(Strings.MADE_BY));
        telegramBtn.setText(t(Strings.TELEGRAM) + ":  ⁦@alaataheri⁩");
        githubBtn.setText(t(Strings.GITHUB) + ":  ⁦alaataheri⁩");
        suppressWaSave = true;
        waEdit.setText(currentWaMessage());
        suppressWaSave = false;
        settingsBubble.setText(currentWaMessage());
        updateResultPreview();
    }


    // ---------- خانات الرقم الملونة وصورته المكبّرة ----------

    private GradientDrawable digitBoxBg(int bg, int border) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(8));
        d.setStroke(dp(2), border);
        return d;
    }

    /**
     * بناء خانات رقم في صف LTR: العادية رمادية، والملتبسة 6/8/9 بنفسجية
     * دائمًا، وغير المؤكدة من التصويت حمراء الخلفية والنص والحدود.
     */
    private void buildDigitBoxesInto(LinearLayout row, String digits,
                                     boolean[] uncertain, boolean tappable) {
        row.removeAllViews();
        for (int i = 0; i < digits.length(); i++) {
            char ch = digits.charAt(i);
            TextView box = new TextView(this);
            box.setText(String.valueOf(ch));
            box.setTextSize(23);
            box.setTypeface(Typeface.DEFAULT_BOLD);
            box.setGravity(Gravity.CENTER);
            boolean confusable = ch == '6' || ch == '8' || ch == '9';
            boolean unsure = uncertain != null && i < uncertain.length && uncertain[i];
            if (unsure) {
                box.setTextColor(0xFFB71C1C);
                box.setBackground(digitBoxBg(0xFFFFCDD2, 0xFFE53935));
            } else if (confusable) {
                box.setTextColor(0xFF6A1B9A);
                box.setBackground(digitBoxBg(0xFFF3E5F5, 0xFFBA68C8));
            } else {
                box.setTextColor(0xFF212121);
                box.setBackground(digitBoxBg(0xFFECEFF1, 0xFFB0BEC5));
            }
            if (tappable) {
                final int index = i;
                box.setOnClickListener(v -> showDigitPicker(index));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            row.addView(box, lp);
        }
    }

    /** مزامنة خانات لوحة النتيجة مع حقل الرقم الحالي */
    private void rebuildDigitBoxes() {
        if (digitRow == null || numberEdit == null) return;
        String digits = PhoneExtractor.normalizeDigits(
                numberEdit.getText().toString()).replaceAll("[^0-9]", "");
        if (digits.length() != 10) {
            digitRow.setVisibility(View.GONE);
            digitHint.setVisibility(View.GONE);
            return;
        }
        buildDigitBoxesInto(digitRow, digits, uncertainDigits, true);
        digitRow.setVisibility(View.VISIBLE);
        digitHint.setVisibility(View.VISIBLE);
    }

    /** منتقي 0-9 لتصحيح خانة واحدة دون إعادة كتابة الرقم كله */
    private void showDigitPicker(final int index) {
        String digits = PhoneExtractor.normalizeDigits(
                numberEdit.getText().toString()).replaceAll("[^0-9]", "");
        if (digits.length() != 10 || index < 0 || index >= 10) return;
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        grid.setPadding(dp(16), dp(12), dp(16), dp(12));
        AlertDialog dialog = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(t(Strings.TAP_DIGIT_FIX))
                .setView(grid)
                .setNegativeButton(t(Strings.CANCEL), null)
                .create();
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 5; c++) {
                final int digit = r * 5 + c;
                Button b = bigButton(String.valueOf(digit), 0xFFECEFF1, 0xFF212121);
                b.setTextSize(22);
                b.setOnClickListener(v -> {
                    String cur = PhoneExtractor.normalizeDigits(
                            numberEdit.getText().toString()).replaceAll("[^0-9]", "");
                    if (cur.length() == 10) {
                        String fixed = cur.substring(0, index) + digit
                                + cur.substring(index + 1);
                        uncertainDigits[index] = false;
                        numberEdit.setText(fixed);
                    }
                    dialog.dismiss();
                });
                row.addView(b, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
            }
            grid.addView(row);
        }
        trackDialog(dialog);
        dialog.show();
    }

    /** شريط رقم وهمي لمعاينة الإعدادات الحية (لا رقم حقيقي) */
    private Bitmap dummyNumberStrip() {
        Bitmap bitmap = Bitmap.createBitmap(900, 130, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextSize(84);
        String dummy = "0506891234";
        float x = 55;
        for (int i = 0; i < dummy.length(); i++) {
            canvas.drawText(String.valueOf(dummy.charAt(i)), x, 95, paint);
            x += 82;
        }
        return bitmap;
    }

    /** تطبيع نص عنصر OCR إلى خانات فقط مع إصلاح التباسات الحروف */
    private static String elementDigits(String text) {
        String n = PhoneExtractor.normalizeDigits(text == null ? "" : text);
        StringBuilder b = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            switch (c) {
                case 'O': case 'o': case 'Q': case 'q': b.append('0'); break;
                case 'S': case 's': b.append('5'); break;
                case 'I': case 'l': case '|': case '!': b.append('1'); break;
                case 'B': case 'b': b.append('8'); break;
                case 'Z': case 'z': b.append('2'); break;
                case 'G': case 'g': b.append('6'); break;
                default:
                    if (c >= '0' && c <= '9') b.append(c);
            }
        }
        return b.toString();
    }

    /**
     * قصّ منطقة الرقم من الصورة التي قرأها OCR، بموقع العناصر نفسها:
     * تُجمع خانات عناصر كل سطر ويُبحث عن الرقم فيها، فيُقصّ اتحاد صناديق
     * العناصر المطابقة مع هامش صغير. نسخة مستقلة في الذاكرة فقط، أو null
     * إن تعذّر تحديد الموقع فتظهر اللوحة دون صورة ودون انهيار.
     */
    private Bitmap cropNumberImage(Text result, Bitmap source,
                                   PhoneExtractor.Candidate candidate) {
        if (result == null || source == null || source.isRecycled()
                || candidate == null) return null;
        try {
            String[] variants = {candidate.display, candidate.international,
                    candidate.display.length() == 10
                            ? candidate.display.substring(1) : candidate.display};
            Rect found = null;
            for (Text.TextBlock block : result.getTextBlocks()) {
                for (Text.Line line : block.getLines()) {
                    StringBuilder joined = new StringBuilder();
                    List<int[]> ranges = new ArrayList<>();
                    List<Rect> boxes = new ArrayList<>();
                    for (Text.Element el : line.getElements()) {
                        String d = elementDigits(el.getText());
                        if (d.isEmpty() || el.getBoundingBox() == null) continue;
                        ranges.add(new int[]{joined.length(),
                                joined.length() + d.length()});
                        boxes.add(el.getBoundingBox());
                        joined.append(d);
                    }
                    String all = joined.toString();
                    for (String variant : variants) {
                        int idx = all.indexOf(variant);
                        if (idx < 0) continue;
                        Rect union = null;
                        for (int i = 0; i < ranges.size(); i++) {
                            int[] r = ranges.get(i);
                            if (r[1] > idx && r[0] < idx + variant.length()) {
                                if (union == null) union = new Rect(boxes.get(i));
                                else union.union(boxes.get(i));
                            }
                        }
                        if (union != null) { found = union; break; }
                    }
                    if (found != null) break;
                    // بديل: صندوق السطر كله إن احتوى نصه الرقم
                    if (line.getBoundingBox() != null) {
                        String lineDigits = elementDigits(line.getText());
                        for (String variant : variants) {
                            if (lineDigits.contains(variant)) {
                                found = new Rect(line.getBoundingBox());
                                break;
                            }
                        }
                    }
                    if (found != null) break;
                }
                if (found != null) break;
            }
            if (found == null || found.width() <= 0 || found.height() <= 0) {
                return null;
            }
            int padX = Math.max(10, Math.round(found.width() * 0.04f));
            int padY = Math.max(8, Math.round(found.height() * 0.45f));
            int left = Math.max(0, found.left - padX);
            int top = Math.max(0, found.top - padY);
            int right = Math.min(source.getWidth(), found.right + padX);
            int bottom = Math.min(source.getHeight(), found.bottom + padY);
            if (right - left < 20 || bottom - top < 10) return null;
            Bitmap crop = Bitmap.createBitmap(source, left, top,
                    right - left, bottom - top);
            // نسخة مستقلة: الأصل سيُحرَّر بعد عودة مستمع OCR
            Bitmap copy = crop.copy(Bitmap.Config.ARGB_8888, false);
            if (copy != crop) crop.recycle();
            return copy;
        } catch (Throwable e) {
            return null;
        }
    }

    private void recycleQuietly(Bitmap bitmap) {
        try {
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        } catch (Throwable ignored) { }
    }

    private void clearPendingCrops() {
        for (Bitmap b : pendingCrops) recycleQuietly(b);
        pendingCrops.clear();
        pendingCropReadings.clear();
    }

    private void clearResultCrop() {
        if (numberImage != null) {
            numberImage.setImageBitmap(null);
            numberImage.setVisibility(View.GONE);
        }
        if (compareLabel != null) compareLabel.setVisibility(View.GONE);
        recycleQuietly(resultCrop);
        resultCrop = null;
    }

    // ---------- الكاميرا والمسح ----------

    private void startCamera() {
        final ListenableFuture<ProcessCameraProvider> future;
        try {
            future = ProcessCameraProvider.getInstance(this);
        } catch (Throwable e) {
            onCameraFailed();
            return;
        }
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .setResolutionSelector(new ResolutionSelector.Builder()
                                .setAspectRatioStrategy(
                                        AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                                .setResolutionStrategy(new ResolutionStrategy(
                                        new android.util.Size(1920, 1080),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                                .build())
                        .build();
                analysis.setAnalyzer(analysisExecutor, this::analyzeFrame);
                provider.unbindAll();
                camera = provider.bindToLifecycle(this,
                        CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
                permissionPanel.setVisibility(View.GONE);
                // إنشاء قارئ النص بعد ظهور الواجهة وبدء الكاميرا، بمعالجة خطأ
                ensureRecognizer();
            } catch (Throwable e) {
                onCameraFailed();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void onCameraFailed() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            permissionPanel.setVisibility(View.VISIBLE);
        } else {
            Toast.makeText(this, t(Strings.CAMERA_FAILED), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * تحليل إطار حي: بالتناوب إطار كامل ثم قصّ منطقة الإطار الأخضر مكبّرًا
     * ومعزز التباين. أي فشل OCR يظهر في سطر الحالة/التشخيص ولا يصمت أبدًا.
     */
    private void analyzeFrame(ImageProxy proxy) {
        long now = System.currentTimeMillis();
        if (!scanning || now - lastFrameAt < 350) {
            proxy.close();
            return;
        }
        TextRecognizer rec = recognizer;
        if (rec == null) {
            // إعادة محاولة التهيئة دوريًا: فشل عابر عند البدء لا يعطّل المسح للأبد
            if (now - lastEnsureAt > 3000) {
                lastEnsureAt = now;
                rec = ensureRecognizer();
            }
            if (rec == null) {
                proxy.close();
                return;
            }
        }
        lastFrameAt = now;
        // ثلاث معالجات بالتناوب حتى تختلف أخطاء 6/8/9 بين القراءات فيصحّحها التصويت
        final int treatment = (int) (frameSeq++ % 3);
        Bitmap upright = null;
        Bitmap toOcr = null;
        try {
            upright = bitmapFromProxy(proxy);
            int rotation = proxy.getImageInfo().getRotationDegrees();
            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(upright, 0, 0,
                        upright.getWidth(), upright.getHeight(), m, true);
                if (rotated != upright) upright.recycle();
                upright = rotated;
            }
            toOcr = treatment == 0 ? upright
                    : frameCropEnhanced(upright, treatment == 2);
            final Bitmap ocrBitmap = toOcr;
            final Bitmap fullBitmap = upright;
            framesAnalyzed++;
            rec.process(InputImage.fromBitmap(ocrBitmap, 0))
                    .addOnSuccessListener(result -> {
                        lastOcrError = null;
                        lastOcrSnippet = snippet(result.getText());
                        updateDiag();
                        if (scanning) onOcrResult(result, ocrBitmap);
                    })
                    .addOnFailureListener(e -> {
                        lastOcrError = errorText(e);
                        updateDiag();
                    })
                    .addOnCompleteListener(task -> {
                        if (ocrBitmap != fullBitmap && !ocrBitmap.isRecycled()) {
                            ocrBitmap.recycle();
                        }
                        if (!fullBitmap.isRecycled()) fullBitmap.recycle();
                        proxy.close();
                    });
        } catch (Throwable e) {
            lastOcrError = errorText(e);
            updateDiag();
            if (toOcr != null && toOcr != upright && !toOcr.isRecycled()) toOcr.recycle();
            if (upright != null && !upright.isRecycled()) upright.recycle();
            proxy.close();
        }
    }

    /** Bitmap من إطار RGBA_8888 مع احترام rowStride */
    private Bitmap bitmapFromProxy(ImageProxy proxy) {
        ImageProxy.PlaneProxy plane = proxy.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int width = proxy.getWidth();
        int height = proxy.getHeight();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        buffer.rewind();
        if (pixelStride == 4 && rowStride == width * 4) {
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.copyPixelsFromBuffer(buffer);
            return bitmap;
        }
        int paddedWidth = rowStride / pixelStride;
        Bitmap padded = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888);
        padded.copyPixelsFromBuffer(buffer);
        Bitmap cropped = Bitmap.createBitmap(padded, 0, 0, width, height);
        if (cropped != padded) padded.recycle();
        return cropped;
    }

    /**
     * قصّ منطقة الإطار الأخضر تقريبًا من الصورة المعتدلة، مكبّرًا ومعزز
     * التباين، وبحدّة معززة (sharpen) في المعالجة الثالثة.
     */
    private Bitmap frameCropEnhanced(Bitmap upright, boolean sharpen) {
        int w = upright.getWidth();
        int h = upright.getHeight();
        int left = Math.round(w * 0.03f);
        int top = Math.round(h * 0.24f);
        int cropW = Math.min(w - left, Math.round(w * 0.94f));
        int cropH = Math.min(h - top, Math.round(h * 0.28f));
        Bitmap crop = Bitmap.createBitmap(upright, left, top, cropW, cropH);
        int targetW = Math.min(1800, cropW * 2);
        int targetH = Math.max(1, Math.round(cropH * (targetW / (float) cropW)));
        Bitmap scaled = Bitmap.createScaledBitmap(crop, targetW, targetH, true);
        if (scaled != crop) crop.recycle();
        Bitmap enhanced = contrastBitmap(scaled);
        if (enhanced != scaled) scaled.recycle();
        if (!sharpen) return enhanced;
        Bitmap sharp = sharpenBitmap(enhanced);
        if (sharp != enhanced) enhanced.recycle();
        return sharp;
    }

    /** حدّة بالتفاف 3x3: يبرز حواف الخانات على الورق الحراري المنحني */
    private Bitmap sharpenBitmap(Bitmap src) {
        int w = src.getWidth(), h = src.getHeight();
        if (w < 3 || h < 3) return src;
        int[] in = new int[w * h];
        int[] out = new int[w * h];
        src.getPixels(in, 0, w, 0, 0, w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    out[i] = in[i];
                    continue;
                }
                int center = in[i] & 0xFF;
                int v = 5 * center
                        - (in[i - w] & 0xFF) - (in[i + w] & 0xFF)
                        - (in[i - 1] & 0xFF) - (in[i + 1] & 0xFF);
                v = v < 0 ? 0 : (v > 255 ? 255 : v);
                out[i] = 0xFF000000 | (v << 16) | (v << 8) | v;
            }
        }
        Bitmap result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        result.setPixels(out, 0, w, 0, 0, w, h);
        return result;
    }

    /**
     * نتيجة إطار حي: الرقم السعودي يمر بتصويت الخانات بين المعالجات
     * الثلاث (تطابقان = حسم فوري، اختلاف = أغلبية مع تحذير الخانات
     * المختلف عليها)، وغير السعودي الضعيف يبقى على تأكيد النافذة القديم.
     * قصّ صورة الرقم يُنسخ هنا قبل تحرير صورة الإطار في onComplete.
     */
    private void onOcrResult(Text result, Bitmap ocrBitmap) {
        List<PhoneExtractor.Candidate> candidates =
                PhoneExtractor.extract(result.getText());
        PhoneExtractor.Candidate saudi = null;
        for (PhoneExtractor.Candidate c : candidates) {
            if (c.saudi) { saudi = c; break; }
        }
        if (saudi == null) {
            PhoneExtractor.Candidate confirmed = confirmTracker.observe(
                    candidates, System.currentTimeMillis());
            if (confirmed == null) return;
            scanning = false;
            vibrate();
            List<PhoneExtractor.Candidate> ordered = new ArrayList<>();
            ordered.add(confirmed);
            for (PhoneExtractor.Candidate c : candidates) {
                if (!c.international.equals(confirmed.international)) {
                    ordered.add(c);
                }
            }
            showResult(ordered, null, null, true, true, HistoryLog.SOURCE_CAMERA, -1);
            return;
        }
        Bitmap crop = cropNumberImage(result, ocrBitmap, saudi);
        if (crop != null) {
            pendingCrops.add(crop);
            pendingCropReadings.add(saudi.display);
            while (pendingCrops.size() > 6) {
                recycleQuietly(pendingCrops.remove(0));
                pendingCropReadings.remove(0);
            }
        }
        DigitVoter.Result voted =
                digitVoter.observe(saudi.display, System.currentTimeMillis());
        if (voted != null) {
            finishVoted(voted, candidates);
            return;
        }
        if (digitVoter.hasPending()) {
            // حسم بالأغلبية عند انتهاء النافذة ولو لم تأتِ قراءة جديدة
            final int token = ++voteExpiryToken;
            resultPanel.postDelayed(() -> {
                if (!scanning || token != voteExpiryToken) return;
                DigitVoter.Result expired =
                        digitVoter.expire(System.currentTimeMillis());
                if (expired != null) finishVoted(expired, null);
            }, DigitVoter.WINDOW_MS + 150);
        }
    }

    /** عرض نتيجة التصويت مع صورة الرقم المكبّرة وخاناته المحذّرة */
    private void finishVoted(DigitVoter.Result voted,
                             List<PhoneExtractor.Candidate> frameCandidates) {
        scanning = false;
        voteExpiryToken++;
        vibrate();
        PhoneExtractor.Candidate winner =
                PhoneExtractor.validateManual(voted.display);
        if (winner == null) {
            clearPendingCrops();
            scanning = true;
            return;
        }
        List<PhoneExtractor.Candidate> ordered = new ArrayList<>();
        ordered.add(winner);
        if (frameCandidates != null) {
            for (PhoneExtractor.Candidate c : frameCandidates) {
                if (!c.international.equals(winner.international)) {
                    ordered.add(c);
                }
            }
        }
        // صورة قراءة مطابقة للنتيجة أولًا، وإلا أول صورة متاحة
        Bitmap chosen = null;
        for (int i = 0; i < pendingCrops.size(); i++) {
            if (pendingCropReadings.get(i).equals(voted.display)) {
                chosen = pendingCrops.get(i);
                break;
            }
        }
        if (chosen == null && !pendingCrops.isEmpty()) {
            chosen = pendingCrops.get(0);
        }
        for (Bitmap b : pendingCrops) {
            if (b != chosen) recycleQuietly(b);
        }
        pendingCrops.clear();
        pendingCropReadings.clear();
        showResult(ordered, chosen, voted.uncertain, true, true,
                HistoryLog.SOURCE_CAMERA, -1);
    }

    // ---------- تشخيص ظاهر ----------

    private static String errorText(Throwable e) {
        if (e == null) return "?";
        String msg = e.getMessage();
        return e.getClass().getSimpleName() + (msg != null ? ": " + msg : "");
    }

    private static String snippet(String text) {
        if (text == null) return null;
        String flat = text.replaceAll("\\s+", " ").trim();
        if (flat.isEmpty()) return null;
        return flat.length() > 110 ? flat.substring(0, 110) + "…" : flat;
    }

    /** تحديث سطر الحالة والتشخيص من أي خيط، دون حفظ أي شيء */
    private void updateDiag() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnUiThread(this::updateDiag);
            return;
        }
        if (diagView == null) return;
        StringBuilder b = new StringBuilder();
        b.append(t(Strings.DIAG_FRAMES)).append(": ").append(framesAnalyzed);
        if (lastOcrError != null) {
            b.append(" | ").append(t(Strings.OCR_ERROR)).append(": ").append(lastOcrError);
            statusView.setText(t(Strings.SEARCHING) + " — "
                    + t(Strings.OCR_ERROR) + ": " + lastOcrError);
        } else {
            statusView.setText(t(Strings.SEARCHING));
            b.append(" | ").append(t(Strings.LAST_OCR)).append(": ")
                    .append(lastOcrSnippet != null ? lastOcrSnippet : "—");
        }
        diagView.setText(b.toString());
    }

    /**
     * اختبار قارئ النص برقم وهمي مرسوم: يفصل عطل المحرك/النموذج
     * عن عطل الكاميرا أو الاستخراج، والنتيجة قابلة للنسخ حرفيًا.
     */
    private void runOcrSelfTest() {
        TextRecognizer rec = ensureRecognizer();
        if (rec == null) {
            showTextDialog(t(Strings.TEST_OCR),
                    t(Strings.OCR_FAILED) + "\n"
                            + (lastOcrError != null ? lastOcrError : ""));
            return;
        }
        Bitmap bitmap = Bitmap.createBitmap(1000, 340, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(120);
        canvas.drawText("0501234567", 60, 210, paint);
        try {
            rec.process(InputImage.fromBitmap(bitmap, 0))
                    .addOnSuccessListener(result -> {
                        List<PhoneExtractor.Candidate> found =
                                PhoneExtractor.extract(result.getText());
                        String body = t(Strings.LAST_OCR) + ": \""
                                + result.getText().trim() + "\"\n"
                                + (found.isEmpty()
                                        ? t(Strings.NO_NUMBER)
                                        : found.get(0).display);
                        showTextDialog(t(Strings.TEST_OCR), body);
                    })
                    .addOnFailureListener(e -> showTextDialog(t(Strings.TEST_OCR),
                            t(Strings.OCR_ERROR) + ": " + errorText(e)))
                    .addOnCompleteListener(task -> bitmap.recycle());
        } catch (Throwable e) {
            bitmap.recycle();
            showTextDialog(t(Strings.TEST_OCR),
                    t(Strings.OCR_ERROR) + ": " + errorText(e));
        }
    }

    /** حوار نص قابل للتحديد والنسخ (تشخيص/اختبار) */
    private void showTextDialog(String title, String body) {
        try {
            TextView view = new TextView(this);
            view.setText(body);
            view.setTextSize(14);
            view.setTextColor(0xFF212121);
            view.setTypeface(Typeface.MONOSPACE);
            view.setTextIsSelectable(true);
            view.setPadding(dp(18), dp(12), dp(18), dp(12));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(view);
            new AlertDialog.Builder(this,
                    android.R.style.Theme_Material_Light_Dialog_Alert)
                    .setTitle(title)
                    .setView(scroll)
                    .setPositiveButton(t(Strings.COPY_REPORT), (d, w) -> {
                        ClipboardManager cm =
                                (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("diag", body));
                        Toast.makeText(this, t(Strings.COPIED), Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton(t(Strings.CLOSE), null)
                    .show();
        } catch (Throwable ignored) { }
    }

    /** رفع الشريط السفلي واللوحات فوق شريط التنقل، وخفض التلميح تحت شريط الحالة */
    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            if (bottomBar != null) {
                bottomBar.setPadding(dp(6), dp(6), dp(6), dp(14) + nav.bottom);
            }
            if (resultPanel != null) {
                FrameLayout.LayoutParams rp =
                        (FrameLayout.LayoutParams) resultPanel.getLayoutParams();
                rp.bottomMargin = dp(10) + nav.bottom;
                resultPanel.setLayoutParams(rp);
            }
            if (settingsBox != null) {
                settingsBox.setPadding(dp(18), dp(18) + status.top,
                        dp(18), dp(18) + nav.bottom);
            }
            if (historyBox != null) {
                historyBox.setPadding(dp(18), dp(18) + status.top,
                        dp(18), dp(18) + nav.bottom);
            }
            if (updateBox != null) {
                updateBox.setPadding(dp(22), dp(22) + status.top,
                        dp(22), dp(22) + nav.bottom);
            }
            if (hintView != null) {
                FrameLayout.LayoutParams hp =
                        (FrameLayout.LayoutParams) hintView.getLayoutParams();
                hp.topMargin = dp(36) + status.top;
                hintView.setLayoutParams(hp);
            }
            return insets;
        });
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createOneShot(60,
                    VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Throwable ignored) { }
    }

    private void toggleTorch() {
        try {
            if (camera == null || !camera.getCameraInfo().hasFlashUnit()) return;
            torchOn = !torchOn;
            camera.getCameraControl().enableTorch(torchOn);
            flashBtn.setBackground(rounded(torchOn ? 0xFFF9A825 : 0xFF263238, 14));
            flashBtn.setTextColor(torchOn ? 0xFF212121 : Color.WHITE);
        } catch (Throwable ignored) { }
    }

    private void pickFromGallery() {
        try {
            galleryLauncher.launch("image/*");
        } catch (Throwable e) {
            showGalleryFailedDialog(true);
        }
    }

    /**
     * معالجة صورة من المعرض: تغذية راجعة فورية، فكّ مع تصحيح EXIF وتصغير آمن،
     * ثم محاولات OCR متتابعة (كاملة، قصّ علوي مكبّر، قصّ علوي معزز التباين)
     * حتى أول مرشح سعودي؛ لا تُحفظ الصورة في أي مكان.
     */
    private void processGalleryImage(Uri uri) {
        if (galleryProcessing) return;
        TextRecognizer rec = ensureRecognizer();
        if (rec == null) return; // رسالة OCR_FAILED ظهرت، والإدخال اليدوي متاح
        galleryProcessing = true;
        galleryBest = null;
        galleryVoter = new DigitVoter();
        for (Bitmap b : galleryCrops) recycleQuietly(b);
        galleryCrops.clear();
        galleryCropReadings.clear();
        galleryAlternatives.clear();
        galleryOcrOk = false;
        galleryLastText = null;
        galleryLastError = null;
        scanning = false;
        showReadingProgress();
        try {
            analysisExecutor.execute(() -> {
                Bitmap bitmap = null;
                try {
                    bitmap = decodeGalleryBitmap(uri);
                } catch (Throwable ignored) {
                    bitmap = null;
                }
                final Bitmap source = bitmap;
                runOnUiThread(() -> {
                    if (source == null) {
                        finishGallery(null, null, true);
                    } else {
                        tryGalleryAttempt(rec, source, 0);
                    }
                });
            });
        } catch (Throwable e) {
            finishGallery(null, null, true);
        }
    }

    private void showReadingProgress() {
        try {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(20), dp(18), dp(20), dp(18));
            row.addView(new ProgressBar(this));
            TextView label = new TextView(this);
            label.setText(t(Strings.READING_IMAGE));
            label.setTextSize(16);
            label.setTextColor(0xFF212121);
            label.setPadding(dp(14), 0, dp(14), 0);
            row.addView(label);
            progressDialog = new AlertDialog.Builder(this,
                    android.R.style.Theme_Material_Light_Dialog_Alert)
                    .setView(row)
                    .setCancelable(true)
                    .show();
        } catch (Throwable ignored) {
            progressDialog = null;
        }
    }

    private void dismissReadingProgress() {
        try {
            if (progressDialog != null) progressDialog.dismiss();
        } catch (Throwable ignored) { }
        progressDialog = null;
    }

    /** فكّ الصورة بتصغير آمن للذاكرة وتصحيح اتجاه EXIF، دون حفظ أي نسخة */
    private Bitmap decodeGalleryBitmap(Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("no stream");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("not an image");
        }
        int sample = 1;
        while (bounds.outWidth / (sample * 2) > 2600
                || bounds.outHeight / (sample * 2) > 3400) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bitmap;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("no stream");
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new IOException("decode failed");
        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in != null) {
                orientation = new ExifInterface(in).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (Throwable ignored) {
            // PNG ونحوها بلا EXIF: الاتجاه كما هو
        }
        return applyExifOrientation(bitmap, orientation);
    }

    private Bitmap applyExifOrientation(Bitmap bitmap, int orientation) {
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.postScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                m.postRotate(90); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90); break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                m.postRotate(270); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270); break;
            default: return bitmap;
        }
        try {
            Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), m, true);
            if (rotated != bitmap) bitmap.recycle();
            return rotated;
        } catch (Throwable e) {
            return bitmap;
        }
    }

    /**
     * نسخة المحاولة: 0 كاملة، 1 نصف علوي مكبّر، 2 نصف علوي معزز،
     * 3 ثلث علوي معزز، 4 تدوير 90، 5 تدوير 270 (صورة ملتقطة بالعرض)
     */
    private Bitmap galleryVariant(Bitmap source, int attempt) {
        switch (attempt) {
            case 0: return source;
            case 1: return cropTopScaled(source, 0.50f, false);
            case 2: return cropTopScaled(source, 0.50f, true);
            case 3: return cropTopScaled(source, 0.35f, true);
            case 4: return rotateBitmap(source, 90);
            default: return rotateBitmap(source, 270);
        }
    }

    private Bitmap rotateBitmap(Bitmap source, int degrees) {
        Matrix m = new Matrix();
        m.postRotate(degrees);
        return Bitmap.createBitmap(source, 0, 0,
                source.getWidth(), source.getHeight(), m, true);
    }

    private Bitmap cropTopScaled(Bitmap source, float fraction, boolean contrast) {
        int w = source.getWidth();
        int cropH = Math.max(1, Math.round(source.getHeight() * fraction));
        Bitmap crop = Bitmap.createBitmap(source, 0, 0, w, cropH);
        int targetW = w < 2000 ? Math.min(2000, w * 2) : w;
        int targetH = Math.max(1, Math.round(cropH * (targetW / (float) w)));
        Bitmap scaled = Bitmap.createScaledBitmap(crop, targetW, targetH, true);
        if (scaled != crop) crop.recycle();
        if (!contrast) return scaled;
        Bitmap enhanced = contrastBitmap(scaled);
        if (enhanced != scaled) scaled.recycle();
        return enhanced;
    }

    /** رمادي + رفع تباين: يفيد ورق الفواتير الحراري في إضاءة السيارة */
    private Bitmap contrastBitmap(Bitmap src) {
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(),
                Bitmap.Config.ARGB_8888);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0f);
        float c = 1.45f, b = -45f;
        cm.postConcat(new ColorMatrix(new float[]{
                c, 0, 0, 0, b,
                0, c, 0, 0, b,
                0, 0, c, 0, b,
                0, 0, 0, 1, 0}));
        Paint paint = new Paint();
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        new Canvas(out).drawBitmap(src, 0, 0, paint);
        return out;
    }

    private void tryGalleryAttempt(TextRecognizer rec, Bitmap source, int attempt) {
        if (attempt > 5) {
            if (!galleryAlternatives.isEmpty()) {
                DigitVoter.Result expired = galleryVoter.expire(
                        System.currentTimeMillis() + DigitVoter.WINDOW_MS + 1);
                if (expired != null) finishGalleryVoted(source, expired);
                else finishGallerySingle(source);
            } else {
                finishGallery(source, galleryBest, !galleryOcrOk);
            }
            return;
        }
        final Bitmap variant;
        try {
            variant = galleryVariant(source, attempt);
        } catch (Throwable e) {
            tryGalleryAttempt(rec, source, attempt + 1);
            return;
        }
        try {
            rec.process(InputImage.fromBitmap(variant, 0))
                    .addOnSuccessListener(result -> {
                        galleryOcrOk = true;
                        if (galleryLastText == null
                                && result.getText() != null
                                && !result.getText().trim().isEmpty()) {
                            String text = result.getText().trim();
                            galleryLastText = text.length() > 500
                                    ? text.substring(0, 500) + "…" : text;
                        }
                        List<PhoneExtractor.Candidate> candidates =
                                PhoneExtractor.extract(result.getText());
                        PhoneExtractor.Candidate saudi = null;
                        for (PhoneExtractor.Candidate c : candidates) {
                            if (c.saudi) { saudi = c; break; }
                        }
                        if (saudi != null && attempt <= 3) {
                            // تصويت بين معالجات الصورة الأربع، وقصّ صورة
                            // الرقم من نسخة المحاولة قبل تحريرها
                            for (PhoneExtractor.Candidate c : candidates) {
                                boolean known = false;
                                for (PhoneExtractor.Candidate a
                                        : galleryAlternatives) {
                                    if (a.international.equals(c.international)) {
                                        known = true;
                                        break;
                                    }
                                }
                                if (!known) galleryAlternatives.add(c);
                            }
                            Bitmap crop = cropNumberImage(result, variant, saudi);
                            if (crop != null) {
                                galleryCrops.add(crop);
                                galleryCropReadings.add(saudi.display);
                            }
                            DigitVoter.Result voted = galleryVoter.observe(
                                    saudi.display, System.currentTimeMillis());
                            if (variant != source) variant.recycle();
                            if (voted != null) {
                                finishGalleryVoted(source, voted);
                            } else if (attempt == 3) {
                                // انتهت المعالجات: حسم بالأغلبية أو قراءة وحيدة
                                DigitVoter.Result expired = galleryVoter.expire(
                                        System.currentTimeMillis()
                                                + DigitVoter.WINDOW_MS + 1);
                                if (expired != null) {
                                    finishGalleryVoted(source, expired);
                                } else {
                                    finishGallerySingle(source);
                                }
                            } else {
                                tryGalleryAttempt(rec, source, attempt + 1);
                            }
                            return;
                        }
                        if (saudi != null) {
                            // محاولتا التدوير: أول رقم سعودي يحسم، مع صورته
                            Bitmap crop = cropNumberImage(result, variant, saudi);
                            if (variant != source) variant.recycle();
                            finishGallery(source, candidates, false, crop, null);
                            return;
                        }
                        if (attempt == 3 && !galleryAlternatives.isEmpty()) {
                            // وُجد رقم في محاولة سابقة ثم اختفى: احسم بما جُمع
                            if (variant != source) variant.recycle();
                            DigitVoter.Result expired = galleryVoter.expire(
                                    System.currentTimeMillis()
                                            + DigitVoter.WINDOW_MS + 1);
                            if (expired != null) {
                                finishGalleryVoted(source, expired);
                            } else {
                                finishGallerySingle(source);
                            }
                            return;
                        }
                        if (!candidates.isEmpty() && galleryBest == null) {
                            galleryBest = candidates;
                        }
                        if (variant != source) variant.recycle();
                        tryGalleryAttempt(rec, source, attempt + 1);
                    })
                    .addOnFailureListener(e -> {
                        galleryLastError = errorText(e);
                        if (variant != source) variant.recycle();
                        tryGalleryAttempt(rec, source, attempt + 1);
                    });
        } catch (Throwable e) {
            galleryLastError = errorText(e);
            if (variant != source) variant.recycle();
            tryGalleryAttempt(rec, source, attempt + 1);
        }
    }

    /** حسم تصويت المعرض: صورة قراءة مطابقة وخانات محذّرة وبدائل مجمعة */
    private void finishGalleryVoted(Bitmap source, DigitVoter.Result voted) {
        PhoneExtractor.Candidate winner =
                PhoneExtractor.validateManual(voted.display);
        Bitmap chosen = null;
        for (int i = 0; i < galleryCrops.size(); i++) {
            if (galleryCropReadings.get(i).equals(voted.display)) {
                chosen = galleryCrops.get(i);
                break;
            }
        }
        if (chosen == null && !galleryCrops.isEmpty()) {
            chosen = galleryCrops.get(0);
        }
        for (Bitmap b : galleryCrops) {
            if (b != chosen) recycleQuietly(b);
        }
        galleryCrops.clear();
        galleryCropReadings.clear();
        List<PhoneExtractor.Candidate> ordered = new ArrayList<>();
        if (winner != null) ordered.add(winner);
        for (PhoneExtractor.Candidate c : galleryAlternatives) {
            if (winner == null
                    || !c.international.equals(winner.international)) {
                ordered.add(c);
            }
        }
        finishGallery(source, ordered, false, chosen, voted.uncertain);
    }

    /** قراءة سعودية وحيدة من محاولات المعرض: تُعرض بصورتها دون تحذير */
    private void finishGallerySingle(Bitmap source) {
        Bitmap chosen = galleryCrops.isEmpty() ? null : galleryCrops.get(0);
        for (Bitmap b : galleryCrops) {
            if (b != chosen) recycleQuietly(b);
        }
        galleryCrops.clear();
        galleryCropReadings.clear();
        finishGallery(source, new ArrayList<>(galleryAlternatives),
                false, chosen, null);
    }

    private void finishGallery(Bitmap source,
                               List<PhoneExtractor.Candidate> candidates,
                               boolean failedToRead) {
        finishGallery(source, candidates, failedToRead, null, null);
    }

    private void finishGallery(Bitmap source,
                               List<PhoneExtractor.Candidate> candidates,
                               boolean failedToRead, Bitmap crop,
                               boolean[] uncertain) {
        dismissReadingProgress();
        galleryProcessing = false;
        if (source != null && !source.isRecycled()) source.recycle();
        if (candidates != null && !candidates.isEmpty()) {
            vibrate();
            showResult(candidates, crop, uncertain, true, true,
                    HistoryLog.SOURCE_GALLERY, -1);
        } else {
            recycleQuietly(crop);
            for (Bitmap b : galleryCrops) recycleQuietly(b);
            galleryCrops.clear();
            galleryCropReadings.clear();
            showGalleryFailedDialog(failedToRead);
        }
    }

    /**
     * حوار واضح عند فشل المعرض بدل Toast يسهل ألا يُرى، ويعرض الدليل:
     * آخر خطأ فعلي أو أول أسطر النص المقروء، قابلًا للنسخ.
     */
    private void showGalleryFailedDialog(boolean failedToRead) {
        try {
            StringBuilder body = new StringBuilder(t(failedToRead
                    ? Strings.IMAGE_READ_FAILED : Strings.NO_NUMBER_HINT));
            if (galleryLastError != null) {
                body.append("\n\n").append(t(Strings.OCR_ERROR))
                        .append(": ").append(galleryLastError);
            }
            if (galleryLastText != null) {
                body.append("\n\n").append(t(Strings.LAST_OCR))
                        .append(":\n").append(galleryLastText);
            }
            final String report = body.toString();
            TextView view = new TextView(this);
            view.setText(report);
            view.setTextSize(14);
            view.setTextColor(0xFF212121);
            view.setTextIsSelectable(true);
            view.setPadding(dp(18), dp(12), dp(18), dp(12));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(view);
            new AlertDialog.Builder(this,
                    android.R.style.Theme_Material_Light_Dialog_Alert)
                    .setTitle(t(Strings.NO_NUMBER))
                    .setView(scroll)
                    .setPositiveButton(t(Strings.MANUAL), (d, w) -> {
                        resumeScanningIfIdle();
                        showManualDialog();
                    })
                    .setNeutralButton(t(Strings.COPY_REPORT), (d, w) -> {
                        ClipboardManager cm =
                                (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("diag", report));
                        Toast.makeText(this, t(Strings.COPIED), Toast.LENGTH_SHORT).show();
                        resumeScanningIfIdle();
                    })
                    .setNegativeButton(t(Strings.CLOSE),
                            (d, w) -> resumeScanningIfIdle())
                    .setOnCancelListener(d -> resumeScanningIfIdle())
                    .show();
        } catch (Throwable e) {
            resumeScanningIfIdle();
        }
    }

    private void resumeScanningIfIdle() {
        if (resultPanel.getVisibility() != View.VISIBLE
                && settingsPanel.getVisibility() != View.VISIBLE
                && historyPanel.getVisibility() != View.VISIBLE) {
            confirmTracker.clear();
            digitVoter.clear();
            clearPendingCrops();
            scanning = true;
        }
    }

    private void showManualDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_PHONE);
        input.setHint(t(Strings.MANUAL_HINT));
        input.setTextDirection(View.TEXT_DIRECTION_LTR);
        input.setGravity(Gravity.CENTER);
        input.setTextSize(22);
        styleEditText(input);
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(t(Strings.MANUAL_TITLE))
                .setView(input)
                .setPositiveButton(t(Strings.OK), (d, w) -> {
                    PhoneExtractor.Candidate c =
                            PhoneExtractor.validateManual(input.getText().toString());
                    if (c == null) {
                        Toast.makeText(this, t(Strings.INVALID), Toast.LENGTH_LONG).show();
                    } else {
                        java.util.List<PhoneExtractor.Candidate> one =
                                new java.util.ArrayList<>();
                        one.add(c);
                        showResult(one);
                    }
                })
                .setNegativeButton(t(Strings.CANCEL), null)
                .show();
    }

    // ---------- لوحة النتيجة ----------

    private void showResult(List<PhoneExtractor.Candidate> candidates) {
        // إدخال يدوي: لا يُحفظ كآخر فاتورة، لكنه يدخل السجل كغيره
        showResult(candidates, null, null, false, true,
                HistoryLog.SOURCE_MANUAL, -1);
    }

    /**
     * لوحة النتيجة: صورة الرقم مكبّرة (إن وُجدت ومفعّلة) فوق خاناته
     * الملونة، وحقل التعديل الكامل باقٍ، والأزرار تعمل فورًا بلا تأكيد.
     */
    /**
     * historyId: ‏-1 قيد سجل جديد لهذا العرض (الحفظ إجباري دائمًا)،
     * ‏-2 استعادة آخر فاتورة بلا قيد جديد (يُربط بأحدث قيد بنفس الرقم
     * إن وُجد حتى تُعلَّم أفعاله)، وقيمة موجبة قيد موجود فُتح من السجل.
     */
    private void showResult(List<PhoneExtractor.Candidate> candidates,
                            Bitmap crop, boolean[] uncertain,
                            boolean saveLast, boolean unpaidInitial,
                            String source, long historyId) {
        scanning = false;
        confirmTracker.clear();
        digitVoter.clear();
        voteExpiryToken++;
        uncertainDigits = uncertain != null
                ? uncertain.clone() : new boolean[10];
        if (resultCrop != null && resultCrop != crop) {
            recycleQuietly(resultCrop);
        }
        resultCrop = crop;
        boolean showCrop = crop != null
                && prefs.getBoolean("show_number_image", true);
        if (showCrop) {
            numberImage.setImageBitmap(crop);
            numberImage.setVisibility(View.VISIBLE);
            compareLabel.setText(t(Strings.COMPARE_INVOICE));
            compareLabel.setVisibility(View.VISIBLE);
        } else {
            // الصورة مخفية بمفتاح الإعدادات لكنها تبقى محفوظة للاستعادة
            numberImage.setImageBitmap(null);
            numberImage.setVisibility(View.GONE);
            compareLabel.setVisibility(View.GONE);
        }
        candidatesBox.removeAllViews();
        boolean multiple = candidates.size() > 1;
        chooseLabel.setVisibility(multiple ? View.VISIBLE : View.GONE);
        if (multiple) {
            for (PhoneExtractor.Candidate c : candidates) {
                Button b = bigButton(c.display, 0xFFECEFF1, 0xFF212121);
                b.setTextDirection(View.TEXT_DIRECTION_LTR);
                b.setOnClickListener(v -> {
                    // اختيار مرشح آخر: الصورة والتحذير كانا للأول،
                    // والمحفوظ يتبع الاختيار دون صورة
                    clearResultCrop();
                    uncertainDigits = new boolean[10];
                    if (currentHistoryId >= 0) {
                        historyLog.updateNumber(currentHistoryId, c.display);
                        persistHistory();
                    }
                    numberEdit.setText(c.display);
                    if (currentResultSaved) {
                        prefs.edit().putInt("last_uncertain", 0).apply();
                        deleteSavedCropFile();
                    }
                });
                candidatesBox.addView(b, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));
            }
        }
        currentResultSaved = false;
        if (historyId >= 0) {
            currentHistoryId = historyId;
        } else if (historyId == -1) {
            // كل عرض مؤكد قيد واحد في السجل، إجباريًا دون خيار إيقاف
            currentHistoryId = historyLog.add(candidates.get(0).display,
                    source, System.currentTimeMillis()).id;
            persistHistory();
        } else {
            currentHistoryId = historyLog.latestIdForNumber(
                    candidates.get(0).display);
        }
        numberEdit.setText(candidates.get(0).display);
        rebuildDigitBoxes();
        unpaidSwitch.setChecked(unpaidInitial);
        updateResultPreview();
        resultPanel.setVisibility(View.VISIBLE);
        resultPanel.bringToFront();
        if (saveLast) saveLastResult(candidates.get(0).display);
    }

    // ---------- آخر فاتورة واحدة محفوظة للاستعادة ----------

    private java.io.File savedCropFile() {
        return new java.io.File(getFilesDir(), "last_number_crop.png");
    }

    private void deleteSavedCropFile() {
        try { savedCropFile().delete(); } catch (Throwable ignored) { }
    }

    /** حفظ آخر نتيجة مؤكدة فقط: الرقم والخانات غير المؤكدة وحالة
     *  مفتاح غير مدفوع وصورة الرقم المقصوصة، داخل تخزين البرنامج الخاص. */
    private void saveLastResult(String display) {
        if (display == null || !display.matches("05[0-9]{8}")) return;
        prefs.edit()
                .putString("last_number", display)
                .putInt("last_uncertain",
                        LastResult.encodeUncertain(uncertainDigits))
                .putBoolean("last_unpaid", unpaidSwitch.isChecked())
                .apply();
        currentResultSaved = true;
        if (resultCrop != null && !resultCrop.isRecycled()) {
            try (java.io.FileOutputStream out =
                         new java.io.FileOutputStream(savedCropFile())) {
                resultCrop.compress(Bitmap.CompressFormat.PNG, 100, out);
            } catch (Throwable ignored) {
                deleteSavedCropFile();
            }
        } else {
            deleteSavedCropFile();
        }
    }

    /** تصحيح خانة أو تعديل الرقم يحدّث آخر فاتورة وقيد السجل الحالي. */
    private void persistEditedNumber() {
        if (numberEdit == null) return;
        PhoneExtractor.Candidate c = PhoneExtractor.validateManual(
                numberEdit.getText().toString());
        if (c == null) return;
        if (currentHistoryId >= 0
                && historyLog.updateNumber(currentHistoryId, c.display)) {
            persistHistory();
        }
        if (!currentResultSaved) return;
        String digits = PhoneExtractor.normalizeDigits(
                numberEdit.getText().toString()).replaceAll("[^0-9]", "");
        if (!digits.matches("05[0-9]{8}")) return;
        prefs.edit()
                .putString("last_number", digits)
                .putInt("last_uncertain",
                        LastResult.encodeUncertain(uncertainDigits))
                .apply();
    }

    private void persistHistory() {
        prefs.edit().putString("history_log", historyLog.serialize()).apply();
    }

    private void clearSavedLastResult() {
        prefs.edit().remove("last_number").remove("last_uncertain")
                .remove("last_unpaid").apply();
        deleteSavedCropFile();
        currentResultSaved = false;
    }

    /** عند فتح البرنامج: استعادة آخر فاتورة إن اختارها ووُجدت،
     *  وإلا مسح جديد بالكاميرا مباشرة. صورة تالفة/مفقودة = رقم بلا صورة. */
    private void restoreLastResultIfWanted() {
        String saved = prefs.getString("last_number", null);
        if (!LastResult.shouldRestore(prefs.getString("open_mode", null), saved)) {
            return;
        }
        PhoneExtractor.Candidate c = PhoneExtractor.validateManual(saved);
        if (c == null) return;
        Bitmap crop = null;
        try {
            java.io.File f = savedCropFile();
            if (f.exists()) crop = BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (Throwable ignored) {
            crop = null;
        }
        boolean[] uncertain = LastResult.decodeUncertain(
                prefs.getInt("last_uncertain", 0));
        java.util.List<PhoneExtractor.Candidate> one =
                new java.util.ArrayList<>();
        one.add(c);
        showResult(one, crop, uncertain, true,
                prefs.getBoolean("last_unpaid", true),
                HistoryLog.SOURCE_CAMERA, -2);
    }

    /** معاينة إعداد الفتح الحية وتحديد الخيار الحالي بعلامة ✓. */
    private void updateOpenModeUi() {
        if (openRestoreBtn == null) return;
        boolean restore = !LastResult.MODE_NEW_SCAN.equals(
                prefs.getString("open_mode", null));
        openRestoreBtn.setText(t(Strings.OPEN_RESTORE) + (restore ? "  ✓" : ""));
        openNewScanBtn.setText(t(Strings.OPEN_NEW_SCAN) + (restore ? "" : "  ✓"));
        openPreviewImage.setVisibility(restore ? View.VISIBLE : View.GONE);
        openPreviewDigits.setVisibility(restore ? View.VISIBLE : View.GONE);
        openPreviewText.setText(restore
                ? t(Strings.OPEN_RESTORE)
                : "📷 " + t(Strings.OPEN_NEW_SCAN));
    }

    /** تتبّع حوار مفتوح حتى يغلقه رجوع الجوال قبل الشاشة تحته. */
    private void trackDialog(AlertDialog dialog) {
        openDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (openDialog == dialog) openDialog = null;
        });
    }

    private void hideResultAndRescan() {
        // مسح جديد لا يمحو آخر فاتورة محفوظة حتى تحل نتيجة جديدة محلها
        currentResultSaved = false;
        currentHistoryId = -1;
        resultPanel.setVisibility(View.GONE);
        confirmTracker.clear();
        digitVoter.clear();
        voteExpiryToken++;
        clearPendingCrops();
        clearResultCrop();
        uncertainDigits = new boolean[10];
        scanning = true;
    }

    private String currentWaMessage() {
        String saved = prefs.getString("wa_message", null);
        return saved != null ? saved : t(Strings.DEFAULT_WA);
    }

    /** قصّ جزء «غير مدفوع» من الرسالة عند إطفاء المفتاح */
    private String composedWaMessage() {
        String msg = currentWaMessage();
        if (unpaidSwitch.isChecked()) return msg;
        int idx = msg.indexOf(t(Strings.UNPAID_MARKER));
        if (idx < 0) idx = msg.indexOf(AR_MARKER);
        if (idx < 0) return msg;
        int lineStart = msg.lastIndexOf('\n', idx);
        return msg.substring(0, lineStart >= 0 ? lineStart : idx).trim();
    }

    private boolean hasUnpaidPart() {
        String msg = currentWaMessage();
        return msg.contains(t(Strings.UNPAID_MARKER)) || msg.contains(AR_MARKER);
    }

    private void updateResultPreview() {
        if (waPreviewBubble == null) return;
        unpaidSwitch.setVisibility(hasUnpaidPart() ? View.VISIBLE : View.GONE);
        waPreviewBubble.setText(composedWaMessage());
    }

    private PhoneExtractor.Candidate validatedNumber() {
        PhoneExtractor.Candidate c =
                PhoneExtractor.validateManual(numberEdit.getText().toString());
        if (c == null) {
            Toast.makeText(this, t(Strings.INVALID), Toast.LENGTH_LONG).show();
        }
        return c;
    }

    private void doCall() {
        PhoneExtractor.Candidate c = validatedNumber();
        if (c == null) return;
        boolean direct = prefs.getBoolean("direct_call", false)
                && ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                == PackageManager.PERMISSION_GRANTED;
        Intent i = new Intent(direct ? Intent.ACTION_CALL : Intent.ACTION_DIAL,
                Uri.parse("tel:+" + c.international));
        try {
            startActivity(i);
            if (currentHistoryId >= 0
                    && historyLog.markCall(currentHistoryId,
                            System.currentTimeMillis())) {
                persistHistory();
            }
        } catch (Exception e) {
            Toast.makeText(this, t(Strings.INVALID), Toast.LENGTH_LONG).show();
        }
    }

    // ---------- واتساب: كل النسخ (رسمي/أعمال/معدلة) ----------
    // نفس أسلوب Ever Dialer (SocialAppActions.getInstalledWhatsAppClients):
    // الرسمي والأعمال أولًا إن وجدا، ثم معالجو whatsapp://send كما هم،
    // ومعالجو wa.me/api.whatsapp.com فقط إن دلّت الحزمة أو الاسم على
    // واتساب حتى لا تدخل المتصفحات، دون تكرار.

    private static final class WaClient {
        final String pkg;
        final String label;
        WaClient(String pkg, String label) { this.pkg = pkg; this.label = label; }
    }

    private boolean isPkgInstalled(String pkg) {
        try {
            ApplicationInfo info = getPackageManager().getApplicationInfo(pkg, 0);
            return info.enabled;
        } catch (Exception e) {
            return false;
        }
    }

    private String labelOf(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private List<WaClient> getInstalledWhatsAppClients() {
        PackageManager pm = getPackageManager();
        Map<String, String> found = new LinkedHashMap<>();
        if (isPkgInstalled("com.whatsapp")) {
            found.put("com.whatsapp", labelOf("com.whatsapp"));
        }
        if (isPkgInstalled("com.whatsapp.w4b")) {
            found.put("com.whatsapp.w4b", labelOf("com.whatsapp.w4b"));
        }
        String[] probeUrls = {
                "whatsapp://send?phone=0",
                "https://wa.me/0",
                "https://api.whatsapp.com/send?phone=0"
        };
        for (int i = 0; i < probeUrls.length; i++) {
            boolean requireWhatsAppName = i > 0;
            List<ResolveInfo> handlers;
            try {
                handlers = pm.queryIntentActivities(
                        new Intent(Intent.ACTION_VIEW, Uri.parse(probeUrls[i])),
                        PackageManager.MATCH_DEFAULT_ONLY);
            } catch (Exception e) {
                continue;
            }
            for (ResolveInfo h : handlers) {
                if (h.activityInfo == null) continue;
                String pkg = h.activityInfo.packageName;
                if (pkg == null || pkg.equals("android")
                        || pkg.startsWith("com.android.internal")
                        || pkg.equals(getPackageName())) continue;
                if (found.containsKey(pkg)) continue;
                String label = labelOf(pkg);
                if (requireWhatsAppName
                        && !pkg.toLowerCase(java.util.Locale.ROOT).contains("whatsapp")
                        && !label.toLowerCase(java.util.Locale.ROOT).contains("whatsapp")) {
                    continue;
                }
                if (!isPkgInstalled(pkg)) continue;
                found.put(pkg, label);
            }
        }
        List<WaClient> clients = new ArrayList<>();
        for (Map.Entry<String, String> e : found.entrySet()) {
            clients.add(new WaClient(e.getKey(), e.getValue()));
        }
        return clients;
    }

    /** فتح المحادثة في نسخة بعينها: wa.me أولًا، وwhatsapp://send بديلًا. */
    private boolean openWhatsAppClientChat(String pkg, String international,
                                           String message) {
        if (!isPkgInstalled(pkg)) return false;
        String waUrl = "https://wa.me/" + international
                + "?text=" + Uri.encode(message);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(waUrl));
            i.setPackage(pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Exception ignored) { }
        // بعض النسخ المعدلة تعالج مخطط whatsapp:// فقط لا روابط wa.me
        try {
            String schemeUrl = "whatsapp://send?phone=" + international
                    + "&text=" + Uri.encode(message);
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(schemeUrl));
            i.setPackage(pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** فتح محادثة واتساب وتسجيل الشارة واسم النسخة عند النجاح فقط. */
    private void openWhatsAppAndMark(WaClient client, String international,
                                     String message) {
        if (openWhatsAppClientChat(client.pkg, international, message)) {
            if (currentHistoryId >= 0
                    && historyLog.markWhatsApp(currentHistoryId,
                            System.currentTimeMillis(), client.label)) {
                persistHistory();
            }
        } else {
            Toast.makeText(this, t(Strings.WA_OPEN_FAILED),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void doWhatsApp() {
        PhoneExtractor.Candidate c = validatedNumber();
        if (c == null) return;
        List<WaClient> clients = getInstalledWhatsAppClients();
        if (clients.isEmpty()) {
            Toast.makeText(this, t(Strings.NO_WHATSAPP), Toast.LENGTH_LONG).show();
            return;
        }
        String message = composedWaMessage();
        String def = prefs.getString("wa_default_pkg", null);
        if (def != null) {
            for (WaClient client : clients) {
                if (client.pkg.equals(def)) {
                    openWhatsAppAndMark(client, c.international, message);
                    return;
                }
            }
            // النسخة الافتراضية حُذفت: عودة للسؤال كل مرة
            prefs.edit().remove("wa_default_pkg").apply();
            updateWaDefaultBtn();
        }
        if (clients.size() == 1) {
            openWhatsAppAndMark(clients.get(0), c.international, message);
            return;
        }
        showWhatsAppPicker(clients, c.international, message);
    }

    /** صف نسخة واتساب بأيقونتها واسمها كما يظهران في الجهاز */
    private LinearLayout waClientRow(WaClient client, boolean checked) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(rounded(0xFFECEFF1, 12));
        ImageView icon = new ImageView(this);
        try {
            Drawable d = getPackageManager().getApplicationIcon(client.pkg);
            icon.setImageDrawable(d);
        } catch (Exception ignored) { }
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView label = new TextView(this);
        label.setText(client.label + (checked ? "  ✓" : ""));
        label.setTextSize(17);
        label.setTextColor(0xFF212121);
        label.setPadding(dp(12), 0, dp(12), 0);
        row.addView(label, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 0));
        return row;
    }

    private void showWhatsAppPicker(List<WaClient> clients, String international,
                                    String message) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(10));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        AlertDialog dialog = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(t(Strings.WA_CHOOSE))
                .setView(scroll)
                .setNegativeButton(t(Strings.CANCEL), null)
                .create();
        for (WaClient client : clients) {
            LinearLayout row = waClientRow(client, false);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                openWhatsAppAndMark(client, international, message);
            });
            box.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        }
        trackDialog(dialog);
        dialog.show();
    }

    private void updateWaDefaultBtn() {
        if (waDefaultBtn == null) return;
        String def = prefs.getString("wa_default_pkg", null);
        String value = (def != null && isPkgInstalled(def))
                ? labelOf(def) : t(Strings.WA_ASK_EVERY_TIME);
        waDefaultBtn.setText(t(Strings.WA_DEFAULT) + ": " + value);
    }

    /** إعداد الافتراضي: اسأل كل مرة، أو نسخة محددة من المكتشفة */
    private void showWhatsAppDefaultDialog() {
        List<WaClient> clients = getInstalledWhatsAppClients();
        String def = prefs.getString("wa_default_pkg", null);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(10));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        AlertDialog dialog = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(t(Strings.WA_DEFAULT))
                .setView(scroll)
                .setNegativeButton(t(Strings.CANCEL), null)
                .create();
        LinearLayout askRow = new LinearLayout(this);
        askRow.setOrientation(LinearLayout.HORIZONTAL);
        askRow.setGravity(Gravity.CENTER_VERTICAL);
        askRow.setPadding(dp(12), dp(14), dp(12), dp(14));
        askRow.setBackground(rounded(0xFFECEFF1, 12));
        TextView askLabel = new TextView(this);
        askLabel.setText(t(Strings.WA_ASK_EVERY_TIME) + (def == null ? "  ✓" : ""));
        askLabel.setTextSize(17);
        askLabel.setTextColor(0xFF212121);
        askRow.addView(askLabel);
        askRow.setOnClickListener(v -> {
            prefs.edit().remove("wa_default_pkg").apply();
            updateWaDefaultBtn();
            dialog.dismiss();
        });
        box.addView(askRow, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        for (WaClient client : clients) {
            LinearLayout row = waClientRow(client, client.pkg.equals(def));
            row.setOnClickListener(v -> {
                prefs.edit().putString("wa_default_pkg", client.pkg).apply();
                updateWaDefaultBtn();
                dialog.dismiss();
            });
            box.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        }
        trackDialog(dialog);
        dialog.show();
    }

    private void doCopy() {
        PhoneExtractor.Candidate c = validatedNumber();
        if (c == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("phone", c.display));
        if (currentHistoryId >= 0
                && historyLog.markCopy(currentHistoryId,
                        System.currentTimeMillis())) {
            persistHistory();
        }
        Toast.makeText(this, t(Strings.COPIED), Toast.LENGTH_SHORT).show();
    }

    // ---------- سجل الأرقام المعروضة (حفظ إجباري، حذف يدوي فقط) ----------

    private void buildHistoryPanel() {
        historyBox = new LinearLayout(this);
        historyBox.setOrientation(LinearLayout.VERTICAL);
        historyBox.setPadding(dp(18), dp(18), dp(18), dp(18));
        historyBox.setBackgroundColor(0xFFFAFAFA);

        historyTitle = new TextView(this);
        historyTitle.setTextSize(22);
        historyTitle.setTypeface(Typeface.DEFAULT_BOLD);
        historyTitle.setTextColor(0xFF212121);
        historyBox.addView(historyTitle);

        historySearch = new EditText(this);
        historySearch.setTextSize(16);
        historySearch.setInputType(InputType.TYPE_CLASS_PHONE);
        historySearch.setTextDirection(View.TEXT_DIRECTION_LTR);
        styleEditText(historySearch);
        historySearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                rebuildHistoryList();
            }
        });
        historyBox.addView(historySearch, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 6));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        historyExportBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        historyExportBtn.setTextSize(15);
        historyExportBtn.setOnClickListener(v -> exportHistory());
        historyClearBtn = bigButton("", 0xFFFFEBEE, 0xFFB71C1C);
        historyClearBtn.setTextSize(15);
        historyClearBtn.setOnClickListener(v -> confirmClearHistory());
        actions.addView(historyExportBtn,
                lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        actions.addView(historyClearBtn,
                lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 3));
        historyBox.addView(actions);

        historyEmpty = new TextView(this);
        historyEmpty.setTextSize(16);
        historyEmpty.setTextColor(0xFF757575);
        historyEmpty.setGravity(Gravity.CENTER);
        historyEmpty.setPadding(0, dp(32), 0, dp(32));
        historyBox.addView(historyEmpty);

        historyList = new LinearLayout(this);
        historyList.setOrientation(LinearLayout.VERTICAL);
        historyBox.addView(historyList);

        historyPanel = new ScrollView(this);
        historyPanel.addView(historyBox);
        historyPanel.setBackgroundColor(0xFFFAFAFA);
        historyPanel.setVisibility(View.GONE);
        root.addView(historyPanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** فتح السجل يوقف المسح تحته، وإغلاقه يرجع لما تحته: الإعدادات إن
     *  فُتح بالضغط المطوّل، والكاميرا إن فُتح بزرها بعد الكشف. */
    private void showHistory(boolean show) {
        historyPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            scanning = false;
            historyPanel.bringToFront();
            rebuildHistoryList();
        } else if (resultPanel.getVisibility() != View.VISIBLE
                && settingsPanel.getVisibility() != View.VISIBLE) {
            scanning = true;
        }
    }

    private String historySourceLabel(String source) {
        if (HistoryLog.SOURCE_GALLERY.equals(source)) return t(Strings.SOURCE_GALLERY);
        if (HistoryLog.SOURCE_MANUAL.equals(source)) return t(Strings.SOURCE_MANUAL);
        return t(Strings.SOURCE_CAMERA);
    }

    private String historyTime(long millis) {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",
                java.util.Locale.US).format(new java.util.Date(millis));
    }

    private String historyClock(long millis) {
        return new java.text.SimpleDateFormat("HH:mm",
                java.util.Locale.US).format(new java.util.Date(millis));
    }

    private TextView historyBadge(String text, int bg, int fg) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        b.setBackground(rounded(bg, 10));
        return b;
    }

    /** شارات القيد: اتصال أزرق، واتساب أخضر باسم النسخة، نُسخ رمادي،
     *  أو «عُرض فقط» إن لم يفعل شيئًا. مع وقت كل فعل. */
    private void addHistoryBadges(LinearLayout row, HistoryLog.Entry e) {
        if (e.callAt > 0) {
            row.addView(historyBadge("📞 " + t(Strings.CALL) + " "
                    + historyClock(e.callAt), 0xFF1565C0, Color.WHITE),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));
        }
        if (e.whatsAppAt > 0) {
            String label = e.whatsAppLabel == null || e.whatsAppLabel.isEmpty()
                    ? t(Strings.WHATSAPP) : e.whatsAppLabel;
            row.addView(historyBadge("💬 " + label + " "
                    + historyClock(e.whatsAppAt), 0xFF25D366, 0xFF06351B),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));
        }
        if (e.copyAt > 0) {
            row.addView(historyBadge(t(Strings.COPIED_BADGE) + " "
                    + historyClock(e.copyAt), 0xFFECEFF1, 0xFF424242),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));
        }
        if (e.shownOnly()) {
            row.addView(historyBadge(t(Strings.SHOWN_ONLY),
                    0xFFF5F5F5, 0xFF757575),
                    lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0, 3));
        }
    }

    private void rebuildHistoryList() {
        if (historyList == null) return;
        historyList.removeAllViews();
        String query = historySearch == null ? ""
                : historySearch.getText().toString();
        java.util.List<HistoryLog.Entry> shown = historyLog.newestFirst(query);
        historyEmpty.setText(t(Strings.HISTORY_EMPTY));
        historyEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        for (HistoryLog.Entry e : shown) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            card.setBackground(rounded(0xFFFFFFFF, 14));

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView number = new TextView(this);
            number.setText(e.number);
            number.setTextSize(22);
            number.setTypeface(Typeface.DEFAULT_BOLD);
            number.setTextColor(0xFF212121);
            number.setTextDirection(View.TEXT_DIRECTION_LTR);
            number.setGravity(Gravity.START);
            top.addView(number, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1, 0));
            Button deleteBtn = bigButton("🗑", 0xFFFFEBEE, 0xFFB71C1C);
            deleteBtn.setTextSize(16);
            deleteBtn.setMinHeight(dp(44));
            deleteBtn.setContentDescription(t(Strings.DELETE_ENTRY));
            deleteBtn.setOnClickListener(v -> confirmDeleteHistoryEntry(e));
            top.addView(deleteBtn, new LinearLayout.LayoutParams(dp(52), dp(44)));
            card.addView(top);

            TextView meta = new TextView(this);
            meta.setText(historyTime(e.shownAt) + "  •  "
                    + historySourceLabel(e.source));
            meta.setTextSize(13);
            meta.setTextColor(0xFF757575);
            meta.setTextDirection(View.TEXT_DIRECTION_LTR);
            meta.setGravity(Gravity.START);
            card.addView(meta);

            LinearLayout badges = new LinearLayout(this);
            badges.setOrientation(LinearLayout.HORIZONTAL);
            badges.setPadding(0, dp(4), 0, 0);
            addHistoryBadges(badges, e);
            card.addView(badges);

            // الضغط يفتح لوحة النتيجة بهذا الرقم (أرقام فقط، بلا صورة)
            // ليعاود الاتصال/الواتساب، والفعل الجديد يحدّث نفس القيد.
            card.setOnClickListener(v -> openHistoryEntry(e));
            card.setOnLongClickListener(v -> {
                confirmDeleteHistoryEntry(e);
                return true;
            });
            historyList.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));
        }
    }

    private void openHistoryEntry(HistoryLog.Entry e) {
        PhoneExtractor.Candidate c = PhoneExtractor.validateManual(e.number);
        if (c == null) {
            Toast.makeText(this, t(Strings.INVALID), Toast.LENGTH_LONG).show();
            return;
        }
        showHistory(false);
        java.util.List<PhoneExtractor.Candidate> one = new java.util.ArrayList<>();
        one.add(c);
        showResult(one, null, null, false, true, e.source, e.id);
    }

    private void confirmDeleteHistoryEntry(HistoryLog.Entry e) {
        AlertDialog dialog = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(t(Strings.DELETE_ENTRY))
                .setMessage(e.number + "\n" + t(Strings.DELETE_ENTRY_CONFIRM))
                .setPositiveButton(t(Strings.DELETE_ENTRY), (d, w) -> {
                    if (historyLog.delete(e.id)) {
                        persistHistory();
                        if (currentHistoryId == e.id) currentHistoryId = -1;
                        rebuildHistoryList();
                        Toast.makeText(this, t(Strings.ENTRY_DELETED),
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(t(Strings.CANCEL), null)
                .create();
        trackDialog(dialog);
        dialog.show();
    }

    private void confirmClearHistory() {
        AlertDialog dialog = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(t(Strings.CLEAR_HISTORY))
                .setMessage(t(Strings.CLEAR_HISTORY_CONFIRM))
                .setPositiveButton(t(Strings.CLEAR_HISTORY), (d, w) -> {
                    historyLog.clear();
                    persistHistory();
                    currentHistoryId = -1;
                    rebuildHistoryList();
                    Toast.makeText(this, t(Strings.HISTORY_CLEARED),
                            Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(t(Strings.CANCEL), null)
                .create();
        trackDialog(dialog);
        dialog.show();
    }

    /** تصدير السجل CSV عبر مشاركة النظام، دون أي إذن جديد. */
    private void exportHistory() {
        StringBuilder csv = new StringBuilder();
        csv.append("number,shown_at,source,call_at,whatsapp_at,whatsapp_app,copied_at\n");
        for (HistoryLog.Entry e : historyLog.newestFirst("")) {
            csv.append(csvCell(e.number)).append(',')
                    .append(csvCell(historyTime(e.shownAt))).append(',')
                    .append(csvCell(historySourceLabel(e.source))).append(',')
                    .append(csvCell(e.callAt > 0 ? historyTime(e.callAt) : ""))
                    .append(',')
                    .append(csvCell(e.whatsAppAt > 0
                            ? historyTime(e.whatsAppAt) : "")).append(',')
                    .append(csvCell(e.whatsAppLabel)).append(',')
                    .append(csvCell(e.copyAt > 0 ? historyTime(e.copyAt) : ""))
                    .append('\n');
        }
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, t(Strings.HISTORY));
            send.putExtra(Intent.EXTRA_TEXT, csv.toString());
            startActivity(Intent.createChooser(send, t(Strings.EXPORT_HISTORY)));
        } catch (Exception ex) {
            Toast.makeText(this, t(Strings.INVALID), Toast.LENGTH_LONG).show();
        }
    }

    private static String csvCell(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    // ---------- الإعدادات ----------

    private void showSettings(boolean show) {
        settingsPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            suppressWaSave = true;
            waEdit.setText(currentWaMessage());
            suppressWaSave = false;
            settingsBubble.setText(currentWaMessage());
            updateWaDefaultBtn();
        } else {
            updateResultPreview();
            // إغلاق الإعدادات بعد فتح السجل منها يعيد المسح إن لا شيء فوق الكاميرا
            if (resultPanel.getVisibility() != View.VISIBLE
                    && historyPanel.getVisibility() != View.VISIBLE) {
                scanning = true;
            }
        }
    }

    private void showLanguageDialog() {
        new AlertDialog.Builder(this)
                .setTitle(t(Strings.LANGUAGE))
                .setSingleChoiceItems(Strings.NAMES, Strings.indexOf(lang), (d, which) -> {
                    lang = Strings.LANGS[which];
                    prefs.edit().putString("lang", lang).apply();
                    applyLanguage();
                    d.dismiss();
                })
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
            @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_CAMERA && granted) {
            startCamera();
        } else if (requestCode == REQ_CALL) {
            if (granted) {
                prefs.edit().putBoolean("direct_call", true).apply();
            } else {
                directSwitch.setChecked(false);
                prefs.edit().putBoolean("direct_call", false).apply();
            }
        }
    }

    @Override
    protected void onDestroy() {
        dismissReadingProgress();
        clearPendingCrops();
        clearResultCrop();
        for (Bitmap b : galleryCrops) recycleQuietly(b);
        galleryCrops.clear();
        recycleQuietly(previewStrip);
        super.onDestroy();
        if (analysisExecutor != null) analysisExecutor.shutdown();
        if (ioExecutor != null) ioExecutor.shutdown();
        if (recognizer != null) {
            try { recognizer.close(); } catch (Throwable ignored) { }
        }
    }


    // ---------- فحص التحديث من GitHub Releases (1.1.0) ----------

    private static final String UPDATE_API =
            "https://api.github.com/repos/alaataheri/Invoice-Phone-Scanner/releases/latest";
    private static final String UPDATE_PAGE =
            "https://github.com/alaataheri/Invoice-Phone-Scanner/releases/latest";

    /** شاشة تحديث كاملة فوق كل شيء: الإجباري منها لا يُغلق بالرجوع. */
    private void buildUpdatePanel() {
        updateBox = new LinearLayout(this);
        updateBox.setOrientation(LinearLayout.VERTICAL);
        updateBox.setPadding(dp(22), dp(22), dp(22), dp(22));
        updateBox.setBackgroundColor(0xFFFAFAFA);

        updateTitle = new TextView(this);
        updateTitle.setTextSize(24);
        updateTitle.setTypeface(Typeface.DEFAULT_BOLD);
        updateTitle.setTextColor(0xFF212121);
        updateBox.addView(updateTitle);

        updateVersion = new TextView(this);
        updateVersion.setTextSize(17);
        updateVersion.setTextColor(0xFF424242);
        updateVersion.setPadding(0, dp(8), 0, 0);
        updateBox.addView(updateVersion);

        updateBody = new TextView(this);
        updateBody.setTextSize(16);
        updateBody.setTextColor(0xFF212121);
        updateBody.setTextIsSelectable(true);
        updateBody.setPadding(dp(14), dp(12), dp(14), dp(12));
        updateBody.setBackground(rounded(0xFFFFFFFF, 14));
        updateBox.addView(updateBody, lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8));

        updateNote = new TextView(this);
        updateNote.setTextSize(14);
        updateNote.setTextColor(0xFFB71C1C);
        updateBox.addView(updateNote);

        updateDownloadBtn = bigButton("", 0xFF2E7D32, Color.WHITE);
        updateDownloadBtn.setOnClickListener(v -> {
            String url = updateDownloadUrl != null
                    ? updateDownloadUrl : UPDATE_PAGE;
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(this, t(Strings.LINK_OPEN_FAILED),
                        Toast.LENGTH_LONG).show();
            }
        });
        updateBox.addView(updateDownloadBtn, lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8));

        updateLaterBtn = bigButton("", 0xFFECEFF1, 0xFF212121);
        updateLaterBtn.setOnClickListener(v -> hideUpdatePanel());
        updateBox.addView(updateLaterBtn, lp(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4));

        updatePanel = new ScrollView(this);
        updatePanel.addView(updateBox);
        updatePanel.setBackgroundColor(0xFFFAFAFA);
        updatePanel.setVisibility(View.GONE);
        root.addView(updatePanel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showUpdatePanel(UpdateChecker.Release release,
                                 boolean mandatory) {
        updateMandatory = mandatory;
        updateDownloadUrl = release.downloadUrl();
        updateVersion.setText(t(Strings.NEW_VERSION) + ": " + release.tag);
        String body = release.body == null ? "" : release.body.trim();
        updateBody.setText(body);
        updateBody.setVisibility(body.isEmpty() ? View.GONE : View.VISIBLE);
        updateNote.setText(mandatory ? t(Strings.UPDATE_MANDATORY_NOTE) : "");
        updateNote.setVisibility(mandatory ? View.VISIBLE : View.GONE);
        updateLaterBtn.setVisibility(mandatory ? View.GONE : View.VISIBLE);
        scanning = false;
        updatePanel.setVisibility(View.VISIBLE);
        updatePanel.scrollTo(0, 0);
    }

    private void hideUpdatePanel() {
        updatePanel.setVisibility(View.GONE);
        updateMandatory = false;
        scanning = true;
    }

    /**
     * فحص أحدث إصدار في الخلفية. عند الفتح (manual=false) أي فشل صامت
     * ولا حجب أبدًا؛ واليدوي من الإعدادات يعرض النتيجة دائمًا.
     */
    private void checkForUpdate(final boolean manual) {
        if (manual && checkUpdatesBtn != null) {
            checkUpdatesBtn.setEnabled(false);
            checkUpdatesBtn.setText(t(Strings.CHECKING_UPDATES));
        }
        ioExecutor.execute(() -> {
            UpdateChecker.Release release = fetchLatestRelease();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (manual && checkUpdatesBtn != null) {
                    checkUpdatesBtn.setEnabled(true);
                    checkUpdatesBtn.setText(t(Strings.CHECK_UPDATES));
                }
                if (release == null) {
                    if (manual) Toast.makeText(this,
                            t(Strings.UPDATE_CHECK_FAILED),
                            Toast.LENGTH_LONG).show();
                    return;
                }
                UpdateChecker.Decision decision = UpdateChecker.decide(
                        appVersionName(), release.tag, release.body);
                switch (decision) {
                    case MANDATORY:
                        showUpdatePanel(release, true);
                        break;
                    case OPTIONAL:
                        showUpdatePanel(release, false);
                        break;
                    case NONE:
                        if (manual) Toast.makeText(this,
                                t(Strings.UP_TO_DATE),
                                Toast.LENGTH_LONG).show();
                        break;
                    default:
                        if (manual) Toast.makeText(this,
                                t(Strings.UPDATE_CHECK_FAILED),
                                Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    /** جلب رد releases/latest؛ null عند أي خطأ شبكة/خادم/تحليل. */
    private UpdateChecker.Release fetchLatestRelease() {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(UPDATE_API).openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "Invoice-Phone-Scanner");
            if (conn.getResponseCode() != 200) return null;
            String json = readAll(conn.getInputStream(), 1024 * 1024);
            return json == null ? null : UpdateChecker.parseRelease(json);
        } catch (Throwable e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String readAll(InputStream in, int maxBytes) throws IOException {
        try (InputStream stream = in;
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = stream.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > maxBytes) return null;
            }
            return new String(out.toByteArray(),
                    java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    // ---------- تصدير/استيراد البيانات (1.1.0) ----------

    /** كتابة ملف النسخة الاحتياطية الذي اختاره أبو عيشه من منتقي النظام. */
    private void writeExport(final Uri uri) {
        ioExecutor.execute(() -> {
            boolean ok = false;
            try {
                Map<String, Object> all = new LinkedHashMap<>();
                for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
                    all.put(e.getKey(), e.getValue());
                }
                if (!all.containsKey("wa_message")) {
                    all.put("wa_message", currentWaMessage());
                }
                if (!all.containsKey("lang")) all.put("lang", lang);
                String cropB64 = null;
                java.io.File crop = savedCropFile();
                if (crop.exists() && crop.length() > 0
                        && crop.length() < 4 * 1024 * 1024) {
                    byte[] bytes = new byte[(int) crop.length()];
                    try (java.io.FileInputStream in =
                                 new java.io.FileInputStream(crop)) {
                        int read = 0;
                        while (read < bytes.length) {
                            int n = in.read(bytes, read, bytes.length - read);
                            if (n < 0) break;
                            read += n;
                        }
                        if (read == bytes.length) {
                            cropB64 = Base64.encodeToString(
                                    bytes, Base64.NO_WRAP);
                        }
                    }
                }
                String json = DataBackup.encode(
                        all, cropB64, System.currentTimeMillis());
                try (OutputStream out =
                             getContentResolver().openOutputStream(uri, "wt")) {
                    if (out == null) throw new IOException("no output");
                    out.write(json.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8));
                }
                ok = true;
            } catch (Throwable ignored) { }
            final boolean done = ok;
            runOnUiThread(() -> Toast.makeText(this,
                    t(done ? Strings.EXPORT_DONE : Strings.EXPORT_FAILED),
                    Toast.LENGTH_LONG).show());
        });
    }

    /** قراءة ملف الاستيراد والتحقق منه، ثم تأكيد قبل الاستبدال. */
    private void readImport(final Uri uri) {
        ioExecutor.execute(() -> {
            DataBackup.Data data = null;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in != null) {
                    String json = readAll(in, 16 * 1024 * 1024);
                    if (json != null) data = DataBackup.decode(json);
                }
            } catch (Throwable ignored) { }
            final DataBackup.Data parsed = data;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (parsed == null) {
                    Toast.makeText(this, t(Strings.IMPORT_FAILED),
                            Toast.LENGTH_LONG).show();
                    return;
                }
                AlertDialog dialog = new AlertDialog.Builder(this,
                        android.R.style.Theme_Material_Light_Dialog_Alert)
                        .setTitle(t(Strings.IMPORT_DATA))
                        .setMessage(t(Strings.IMPORT_CONFIRM))
                        .setPositiveButton(t(Strings.OK),
                                (d, w) -> applyImport(parsed))
                        .setNegativeButton(t(Strings.CANCEL), null)
                        .create();
                trackDialog(dialog);
                dialog.show();
            });
        });
    }

    /** استبدال البيانات الحالية بالمستوردة وتحديث الواجهة كلها. */
    private void applyImport(DataBackup.Data data) {
        // مفاتيح معروفة فقط وبأنواعها، حتى لا يدخل الملف شيئًا غريبًا
        SharedPreferences.Editor editor = prefs.edit().clear();
        for (Map.Entry<String, Object> e : data.prefs.entrySet()) {
            String key = e.getKey();
            Object v = e.getValue();
            switch (key) {
                case "lang":
                case "wa_message":
                case "wa_default_pkg":
                case "open_mode":
                case "last_number":
                case "history_log":
                    if (v instanceof String) editor.putString(key, (String) v);
                    break;
                case "direct_call":
                case "show_number_image":
                case "diag":
                case "last_unpaid":
                    if (v instanceof Boolean) {
                        editor.putBoolean(key, (Boolean) v);
                    }
                    break;
                case "last_uncertain":
                    if (v instanceof Integer) {
                        editor.putInt(key, (Integer) v);
                    }
                    break;
                default:
                    break;
            }
        }
        editor.apply();

        if (data.lastCropPngBase64 != null) {
            try {
                byte[] bytes = Base64.decode(
                        data.lastCropPngBase64, Base64.DEFAULT);
                try (java.io.FileOutputStream out =
                             new java.io.FileOutputStream(savedCropFile())) {
                    out.write(bytes);
                }
            } catch (Throwable ignored) {
                deleteSavedCropFile();
            }
        } else {
            deleteSavedCropFile();
        }

        lang = prefs.getString("lang", "ar");
        historyLog = HistoryLog.deserialize(prefs.getString("history_log", ""));
        currentHistoryId = -1;
        currentResultSaved = false;
        if (resultPanel.getVisibility() == View.VISIBLE) {
            hideResultAndRescan();
        }
        directSwitch.setChecked(prefs.getBoolean("direct_call", false));
        showImageSwitch.setChecked(prefs.getBoolean("show_number_image", true));
        imagePreviewBox.setAlpha(showImageSwitch.isChecked() ? 1f : 0.35f);
        diagSwitch.setChecked(prefs.getBoolean("diag", false));
        applyLanguage();
        Toast.makeText(this, t(Strings.IMPORT_DONE), Toast.LENGTH_LONG).show();
    }

    /** إطار توجيه أفقي ضيق يناسب سطر الرقم في أعلى الفاتورة */
    private static class FrameOverlay extends View {
        private final Paint dim = new Paint();
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);

        FrameOverlay(Context ctx) {
            super(ctx);
            dim.setColor(0x66000000);
            stroke.setColor(0xFF69F0AE);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(5f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float fw = w * 0.88f, fh = h * 0.16f;
            float left = (w - fw) / 2f, top = h * 0.30f;
            RectF rect = new RectF(left, top, left + fw, top + fh);
            canvas.drawRect(0, 0, w, top, dim);
            canvas.drawRect(0, top + fh, w, h, dim);
            canvas.drawRect(0, top, left, top + fh, dim);
            canvas.drawRect(left + fw, top, w, top + fh, dim);
            canvas.drawRoundRect(rect, 24f, 24f, stroke);
        }
    }
}
