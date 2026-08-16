package com.tiptip.andersaucy.tipcalculator;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.math.BigDecimal;
import java.text.NumberFormat;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_SUBTOTAL = "com.tiptip.andersaucy.tipcalculator.SUBTOTAL";
    public static final String EXTRA_TAX = "com.tiptip.andersaucy.tipcalculator.TAX";
    public static final String EXTRA_TIP_PERCENT = "com.tiptip.andersaucy.tipcalculator.TIP_PERCENT";
    public static final String EXTRA_PEOPLE = "com.tiptip.andersaucy.tipcalculator.PEOPLE";
    private AppUpdateManager appUpdateManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        final BigDecimal[] values = {new BigDecimal("18"), BigDecimal.ZERO, BigDecimal.ZERO};
        final int[] peopleValue = {0};
        final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();
        findViewById(R.id.scanReceiptButton).setOnClickListener(v ->
                startActivity(new Intent(this, ReceiptScanActivity.class)));
        appUpdateManager = new AppUpdateManager(this,
                findViewById(R.id.updateButton), findViewById(R.id.updateStatus));
        appUpdateManager.start();
        RadioGroup tipSelect = (RadioGroup) findViewById(R.id.tipSelect);
        tipSelect.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.fifteen) {
                    values[0] = new BigDecimal("15");
                } else if (checkedId == R.id.eighteen) {
                    values[0] = new BigDecimal("18");
                } else if (checkedId == R.id.twenty) {
                    values[0] = new BigDecimal("20");
                }
            }
        });

        Button calcBtn = (Button) findViewById(R.id.calculate_button);
        final TextView instruction = (TextView) findViewById(R.id.instruction);
        final Button next = (Button) findViewById(R.id.secondActivityBtn);
        final View resultCard = findViewById(R.id.resultCard);

        calcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                EditText peopleText = (EditText) findViewById(R.id.people);
                EditText subtotalText = (EditText) findViewById(R.id.subtotal);
                EditText taxText = (EditText) findViewById(R.id.tax);
                TextView resultText = (TextView) findViewById(R.id.resultTextView);

                final String peopleString = peopleText.getText().toString().trim();
                final String subtotalString = subtotalText.getText().toString().trim();
                final String taxString = taxText.getText().toString().trim();

                if (peopleString.isEmpty() || subtotalString.isEmpty()){
                    resultText.setText("");
                    instruction.setVisibility(View.INVISIBLE);
                    next.setVisibility(View.GONE);
                    resultCard.setVisibility(View.GONE);
                    Toast.makeText(getApplicationContext(), getResources().getString(R.string.no_input),
                            Toast.LENGTH_LONG).show();
                }
                else{
                    try {
                        int people = Integer.parseInt(peopleString);
                        BigDecimal subtotal = new BigDecimal(subtotalString);
                        BigDecimal tax = taxString.isEmpty() ? BigDecimal.ZERO : new BigDecimal(taxString);
                        if (people < 1 || people > 12) throw new IllegalArgumentException(getString(R.string.people_range));
                        values[1] = subtotal;
                        values[2] = tax;
                        peopleValue[0] = people;
                        BigDecimal[] equalWeights = new BigDecimal[people];
                        for (int i = 0; i < people; i++) equalWeights[i] = BigDecimal.ONE;
                        ReceiptSplitCalculator.Split equalSplit = ReceiptSplitCalculator.split(
                                subtotal, tax, values[0], equalWeights);
                        StringBuilder result = new StringBuilder();
                        for (int i = 0; i < people; i++) {
                            if (i > 0) result.append('\n');
                            result.append(getString(R.string.person_total_line,
                                    (char) ('A' + i), currencyFormat.format(equalSplit.totals[i])));
                        }
                        resultText.setText(result.toString());
                        instruction.setText(getString(R.string.equal_starting_point,
                                currencyFormat.format(equalSplit.grandTotal)));
                        instruction.setVisibility(View.VISIBLE);
                        next.setVisibility(View.VISIBLE);
                        resultCard.setVisibility(View.VISIBLE);
                    } catch (IllegalArgumentException exception) {
                        resultText.setText("");
                        instruction.setVisibility(View.INVISIBLE);
                        next.setVisibility(View.GONE);
                        resultCard.setVisibility(View.GONE);
                        Toast.makeText(getApplicationContext(), exception.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }
            }
        });

        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getApplicationContext(), SecondActivity.class);
                intent.putExtra(EXTRA_SUBTOTAL, values[1].toPlainString());
                intent.putExtra(EXTRA_TAX, values[2].toPlainString());
                intent.putExtra(EXTRA_TIP_PERCENT, values[0].toPlainString());
                intent.putExtra(EXTRA_PEOPLE, peopleValue[0]);
                startActivity(intent);
            }
        });

    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appUpdateManager != null) appUpdateManager.onResume();
    }

    @Override
    protected void onDestroy() {
        if (appUpdateManager != null) appUpdateManager.destroy();
        super.onDestroy();
    }

}
