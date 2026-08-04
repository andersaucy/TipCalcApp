package com.tiptip.andersaucy.tipcalculator;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.mlkit.common.MlKitException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.io.File;

public class ReceiptScanActivity extends AppCompatActivity {
    private final List<ItemRow> rows = new ArrayList<>();
    private LinearLayout itemsContainer;
    private EditText peopleInput;
    private EditText subtotalInput;
    private EditText taxInput;
    private EditText customTipInput;
    private TextInputLayout customTipContainer;
    private TextView status;
    private ImageView receiptPreview;
    private Uri cameraUri;
    private BigDecimal tipPercent = new BigDecimal("18");

    private final ActivityResultLauncher<String> photoPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) { showPreview(uri); recognize(uri); }
            });
    private final ActivityResultLauncher<Uri> camera = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraUri != null) { showPreview(cameraUri); recognize(cameraUri); }
            });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt_scan);
        peopleInput = findViewById(R.id.receiptPeople);
        subtotalInput = findViewById(R.id.receiptSubtotal);
        taxInput = findViewById(R.id.receiptTax);
        customTipInput = findViewById(R.id.customTip);
        customTipContainer = findViewById(R.id.customTipContainer);
        itemsContainer = findViewById(R.id.extractedItems);
        status = findViewById(R.id.scanStatus);
        receiptPreview = findViewById(R.id.receiptPreview);
        findViewById(R.id.pickReceipt).setOnClickListener(v -> photoPicker.launch("image/*"));
        findViewById(R.id.takeReceiptPhoto).setOnClickListener(v -> takePhoto());
        peopleInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { updateAssignees(); }
        });
        ((RadioGroup) findViewById(R.id.receiptTipGroup)).setOnCheckedChangeListener((group, id) -> {
            if (id == R.id.tip15) tipPercent = new BigDecimal("15");
            else if (id == R.id.tip18) tipPercent = new BigDecimal("18");
            else if (id == R.id.tip20) tipPercent = new BigDecimal("20");
            customTipContainer.setVisibility(id == R.id.tipCustom ? View.VISIBLE : View.GONE);
        });
        findViewById(R.id.calculateShares).setOnClickListener(v -> calculateShares());
    }

    private void recognize(Uri uri) {
        status.setText(R.string.reading_receipt);
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            processImage(recognizer, image, 0);
        } catch (Exception error) {
            String detail = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
            status.setText(getString(R.string.scan_failed_detail, detail));
        }
    }

    private void processImage(TextRecognizer recognizer, InputImage image, int attempt) {
        status.setText(R.string.reading_receipt);
        recognizer.process(image)
                    .addOnSuccessListener(text -> {
                        showResult(ReceiptParser.parse(text.getText()));
                        recognizer.close();
                    })
                    .addOnFailureListener(error -> {
                        recognizer.close();
                        if (error instanceof MlKitException
                                && ((MlKitException) error).getErrorCode() == MlKitException.UNAVAILABLE
                                && attempt < 3) {
                            status.setText(R.string.preparing_ocr_retry);
                            status.postDelayed(() -> processImage(
                                    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
                                    image, attempt + 1), 2500L);
                        } else {
                            showOcrError(null, error);
                        }
                    });
    }

    private void showOcrError(TextRecognizer recognizer, Exception error) {
        String detail = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        status.setText(getString(R.string.scan_failed_detail, detail));
        if (recognizer != null) recognizer.close();
    }

    private void showResult(ReceiptParser.Result result) {
        boolean foundTotals = result.subtotal.signum() > 0 || result.tax.signum() > 0;
        if (result.subtotal.signum() > 0) subtotalInput.setText(result.subtotal.toPlainString());
        if (result.tax.signum() > 0) taxInput.setText(result.tax.toPlainString());
        itemsContainer.removeAllViews();
        rows.clear();
        List<String> assignees = buildAssignees(readPeopleQuietly());
        for (ReceiptParser.Item item : result.items) addItemRow(item, assignees);
        if (rows.isEmpty()) status.setText(foundTotals
                ? R.string.values_found_no_items : R.string.no_values_found);
        else status.setText(getResources().getQuantityString(R.plurals.items_found, rows.size(), rows.size()));
    }

    private void takePhoto() {
        try {
            File directory = new File(getCacheDir(), "receipt_photos");
            if (!directory.exists() && !directory.mkdirs()) throw new IllegalStateException("Could not create photo cache");
            File photo = File.createTempFile("receipt-", ".jpg", directory);
            cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photo);
            camera.launch(cameraUri);
        } catch (Exception error) {
            status.setText(getString(R.string.camera_failed, error.getMessage()));
        }
    }

    private void showPreview(Uri uri) {
        receiptPreview.setImageURI(null);
        receiptPreview.setImageURI(uri);
        receiptPreview.setVisibility(View.VISIBLE);
    }

    private List<String> buildAssignees(int people) {
        List<String> assignees = new ArrayList<>();
        assignees.add(getString(R.string.shared_equally));
        for (int i = 0; i < people; i++) assignees.add(getString(R.string.person_label, (char) ('A' + i)));
        return assignees;
    }

    private void updateAssignees() {
        int people = readPeopleQuietly();
        if (people < 1 || rows.isEmpty()) return;
        List<String> assignees = buildAssignees(people);
        for (ItemRow row : rows) {
            int previous = row.owner.getSelectedItemPosition();
            row.owner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, assignees));
            row.owner.setSelection(Math.min(previous, assignees.size() - 1));
        }
    }

    private void addItemRow(ReceiptParser.Item item, List<String> assignees) {
        View row = getLayoutInflater().inflate(R.layout.row_receipt_item, itemsContainer, false);
        EditText name = row.findViewById(R.id.itemName);
        EditText price = row.findViewById(R.id.itemPrice);
        Spinner owner = row.findViewById(R.id.itemOwner);
        name.setText(item.name);
        price.setText(item.price.toPlainString());
        owner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, assignees));
        rows.add(new ItemRow(name, price, owner));
        itemsContainer.addView(row);
    }

    private void calculateShares() {
        int people = readPeople();
        if (people < 1) return;
        try {
            if (customTipContainer.getVisibility() == View.VISIBLE)
                tipPercent = parseMoney(customTipInput, false);
            BigDecimal subtotal = parseMoney(subtotalInput, false);
            BigDecimal tax = parseMoney(taxInput, true);
            if (rows.isEmpty()) {
                Intent intent = new Intent(this, SecondActivity.class);
                intent.putExtra(MainActivity.EXTRA_SUBTOTAL, subtotal.toPlainString());
                intent.putExtra(MainActivity.EXTRA_TAX, tax.toPlainString());
                intent.putExtra(MainActivity.EXTRA_TIP_PERCENT, tipPercent.toPlainString());
                intent.putExtra(MainActivity.EXTRA_PEOPLE, people);
                startActivity(intent);
                return;
            }
            BigDecimal[] weights = new BigDecimal[people];
            for (int i = 0; i < people; i++) weights[i] = BigDecimal.ZERO;
            for (ItemRow row : rows) {
                BigDecimal price = parseMoney(row.price, false);
                int owner = row.owner.getSelectedItemPosition() - 1;
                if (owner >= 0) weights[owner] = weights[owner].add(price);
                else {
                    BigDecimal part = price.divide(BigDecimal.valueOf(people), 6, RoundingMode.HALF_UP);
                    for (int i = 0; i < people; i++) weights[i] = weights[i].add(part);
                }
            }
            BigDecimal[] totals = ReceiptSplitCalculator.totals(subtotal, tax, tipPercent, weights);
            NumberFormat money = NumberFormat.getCurrencyInstance();
            StringBuilder summary = new StringBuilder();
            for (int i = 0; i < people; i++) {
                if (i > 0) summary.append('\n');
                summary.append(getString(R.string.person_label, (char) ('A' + i)))
                        .append(": ").append(money.format(totals[i]));
            }
            ((TextView) findViewById(R.id.shareResults)).setText(summary.toString());
        } catch (Exception error) {
            Toast.makeText(this, R.string.review_values, Toast.LENGTH_LONG).show();
        }
    }

    private BigDecimal parseMoney(EditText input, boolean blankIsZero) {
        String value = input.getText().toString().trim().replace("$", "").replace(",", "");
        if (blankIsZero && value.isEmpty()) return BigDecimal.ZERO;
        BigDecimal amount = new BigDecimal(value);
        if (amount.signum() < 0) throw new NumberFormatException();
        return amount;
    }

    private int readPeople() {
        try {
            int count = Integer.parseInt(peopleInput.getText().toString().trim());
            if (count < 1 || count > 12) throw new NumberFormatException();
            return count;
        } catch (NumberFormatException error) {
            peopleInput.setError(getString(R.string.people_range));
            return 0;
        }
    }

    private int readPeopleQuietly() {
        try {
            int count = Integer.parseInt(peopleInput.getText().toString().trim());
            return count >= 1 && count <= 12 ? count : 0;
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    private static final class ItemRow {
        final EditText name;
        final EditText price;
        final Spinner owner;
        ItemRow(EditText name, EditText price, Spinner owner) {
            this.name = name; this.price = price; this.owner = owner;
        }
    }
}
