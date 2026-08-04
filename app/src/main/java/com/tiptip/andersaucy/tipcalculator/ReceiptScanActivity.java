package com.tiptip.andersaucy.tipcalculator;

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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

public class ReceiptScanActivity extends AppCompatActivity {
    private final List<ItemRow> rows = new ArrayList<>();
    private LinearLayout itemsContainer;
    private EditText peopleInput;
    private EditText subtotalInput;
    private EditText taxInput;
    private EditText customTipInput;
    private TextView status;
    private BigDecimal tipPercent = new BigDecimal("18");

    private final ActivityResultLauncher<String> photoPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> { if (uri != null) recognize(uri); });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt_scan);
        peopleInput = findViewById(R.id.receiptPeople);
        subtotalInput = findViewById(R.id.receiptSubtotal);
        taxInput = findViewById(R.id.receiptTax);
        customTipInput = findViewById(R.id.customTip);
        itemsContainer = findViewById(R.id.extractedItems);
        status = findViewById(R.id.scanStatus);
        findViewById(R.id.pickReceipt).setOnClickListener(v -> {
            if (readPeople() < 1) return;
            photoPicker.launch("image/*");
        });
        ((RadioGroup) findViewById(R.id.receiptTipGroup)).setOnCheckedChangeListener((group, id) -> {
            if (id == R.id.tip15) tipPercent = new BigDecimal("15");
            else if (id == R.id.tip18) tipPercent = new BigDecimal("18");
            else if (id == R.id.tip20) tipPercent = new BigDecimal("20");
            customTipInput.setVisibility(id == R.id.tipCustom ? View.VISIBLE : View.GONE);
        });
        findViewById(R.id.calculateShares).setOnClickListener(v -> calculateShares());
    }

    private void recognize(Uri uri) {
        status.setText(R.string.reading_receipt);
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(text -> {
                        showResult(ReceiptParser.parse(text.getText()));
                        recognizer.close();
                    })
                    .addOnFailureListener(error -> {
                        status.setText(R.string.scan_failed);
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
                        recognizer.close();
                    });
        } catch (Exception error) {
            status.setText(R.string.scan_failed);
        }
    }

    private void showResult(ReceiptParser.Result result) {
        subtotalInput.setText(result.subtotal.toPlainString());
        taxInput.setText(result.tax.toPlainString());
        itemsContainer.removeAllViews();
        rows.clear();
        int people = readPeople();
        List<String> assignees = new ArrayList<>();
        assignees.add(getString(R.string.shared_equally));
        for (int i = 0; i < people; i++) assignees.add(getString(R.string.person_label, (char) ('A' + i)));
        for (ReceiptParser.Item item : result.items) addItemRow(item, assignees);
        status.setText(getResources().getQuantityString(R.plurals.items_found, rows.size(), rows.size()));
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
        if (people < 1 || rows.isEmpty()) return;
        try {
            if (customTipInput.getVisibility() == View.VISIBLE)
                tipPercent = new BigDecimal(customTipInput.getText().toString().trim());
            BigDecimal tax = new BigDecimal(taxInput.getText().toString().trim());
            BigDecimal[] shares = new BigDecimal[people];
            for (int i = 0; i < people; i++) shares[i] = BigDecimal.ZERO;
            for (ItemRow row : rows) {
                BigDecimal price = new BigDecimal(row.price.getText().toString().trim());
                int owner = row.owner.getSelectedItemPosition() - 1;
                if (owner >= 0) shares[owner] = shares[owner].add(price);
                else {
                    BigDecimal part = price.divide(BigDecimal.valueOf(people), 6, RoundingMode.HALF_UP);
                    for (int i = 0; i < people; i++) shares[i] = shares[i].add(part);
                }
            }
            BigDecimal allocatedSubtotal = BigDecimal.ZERO;
            for (BigDecimal share : shares) allocatedSubtotal = allocatedSubtotal.add(share);
            NumberFormat money = NumberFormat.getCurrencyInstance();
            StringBuilder summary = new StringBuilder();
            for (int i = 0; i < people; i++) {
                BigDecimal taxShare = allocatedSubtotal.signum() == 0 ? BigDecimal.ZERO :
                        tax.multiply(shares[i]).divide(allocatedSubtotal, 6, RoundingMode.HALF_UP);
                BigDecimal tip = shares[i].multiply(tipPercent).divide(new BigDecimal("100"));
                BigDecimal total = shares[i].add(taxShare).add(tip).setScale(2, RoundingMode.HALF_UP);
                if (i > 0) summary.append('\n');
                summary.append(getString(R.string.person_label, (char) ('A' + i))).append(": ").append(money.format(total));
            }
            ((TextView) findViewById(R.id.shareResults)).setText(summary.toString());
        } catch (Exception error) {
            Toast.makeText(this, R.string.review_values, Toast.LENGTH_LONG).show();
        }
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

    private static final class ItemRow {
        final EditText name;
        final EditText price;
        final Spinner owner;
        ItemRow(EditText name, EditText price, Spinner owner) {
            this.name = name; this.price = price; this.owner = owner;
        }
    }
}
