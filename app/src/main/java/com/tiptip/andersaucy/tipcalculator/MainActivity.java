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
    public static final String EXTRA_MESSAGE = "com.tiptip.andersaucy.tipcalculator.ADD";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        final BigDecimal[] values = {new BigDecimal("18"), BigDecimal.ZERO};
        final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();
        findViewById(R.id.scanReceiptButton).setOnClickListener(v ->
                startActivity(new Intent(this, ReceiptScanActivity.class)));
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

                if (peopleString.isEmpty() || subtotalString.isEmpty() || taxString.isEmpty()){
                    resultText.setText("");
                    instruction.setVisibility(View.INVISIBLE);
                    next.setVisibility(View.GONE);
                    Toast.makeText(getApplicationContext(), getResources().getString(R.string.no_input),
                            Toast.LENGTH_LONG).show();
                }
                else{
                    try {
                        int people = Integer.parseInt(peopleString);
                        BigDecimal subtotal = new BigDecimal(subtotalString);
                        BigDecimal tax = new BigDecimal(taxString);
                        values[1] = BillCalculator.sharedChargePerPerson(
                                subtotal, tax, values[0], people);
                        resultText.setText(currencyFormat.format(values[1]));
                        instruction.setVisibility(View.VISIBLE);
                        next.setVisibility(View.VISIBLE);
                    } catch (IllegalArgumentException exception) {
                        resultText.setText("");
                        instruction.setVisibility(View.INVISIBLE);
                        next.setVisibility(View.GONE);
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
                intent.putExtra(EXTRA_MESSAGE, values[1].toPlainString());
                startActivity(intent);
            }
        });

    }

}
