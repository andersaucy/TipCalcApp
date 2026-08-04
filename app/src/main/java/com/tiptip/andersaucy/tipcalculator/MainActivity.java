package com.tiptip.andersaucy.tipcalculator;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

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
        RadioGroup tipSelect = (RadioGroup) findViewById(R.id.tipSelect);
        tipSelect.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                switch (checkedId){
                    case R.id.fifteen:
                        values[0] = new BigDecimal("15");
                        break;
                    case R.id.eighteen:
                        values[0] = new BigDecimal("18");
                        break;
                    case R.id.twenty:
                        values[0] = new BigDecimal("20");
                        break;
                }
            }
        });

        Button calcBtn = (Button) findViewById(R.id.calulate_button);
        final TextView instruction = (TextView) findViewById(R.id.instruction);
        final Button next = (Button) findViewById(R.id.secondActivityBtn);

        calcBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                EditText peopleText = (EditText) findViewById(R.id.people);
                EditText subtotalText = (EditText) findViewById(R.id.subtotal);
                EditText taxText = (EditText) findViewById(R.id.tax);
                TextView resultText = (TextView) findViewById(R.id.resultTextView);

                final String peopleString = peopleText.getText().toString();
                final String subtotalString = subtotalText.getText().toString();
                final String taxString = taxText.getText().toString();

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
                        resultText.setTextColor(Color.rgb(72, 133, 42));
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
