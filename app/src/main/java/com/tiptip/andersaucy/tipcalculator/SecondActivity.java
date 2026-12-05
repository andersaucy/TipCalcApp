package com.tiptip.andersaucy.tipcalculator;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.math.BigDecimal;
import java.text.NumberFormat;

public class SecondActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);

        final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();

        if (getIntent().hasExtra("com.tiptip.andersaucy.tipcalculator.ADD")){

            TextView addText = (TextView) findViewById(R.id.addText);

            String text = getIntent().getExtras().getString("com.tiptip.andersaucy.tipcalculator.ADD");
            final BigDecimal sharedCharge = new BigDecimal(text);
            addText.setText(currencyFormat.format(sharedCharge));

            Button addBtn = (Button) findViewById(R.id.addBtn);
            addBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    EditText a1Text = (EditText) findViewById(R.id.a1);
                    EditText a2Text = (EditText) findViewById(R.id.a2);
                    EditText a3Text = (EditText) findViewById(R.id.a3);
                    EditText a4Text = (EditText) findViewById(R.id.a4);
                    TextView paymentText = (TextView) findViewById(R.id.payAmount);

                    final String[] inputVal = {a1Text.getText().toString().trim(),
                                                a2Text.getText().toString().trim(),
                                                a3Text.getText().toString().trim(),
                                                a4Text.getText().toString().trim()};
                    BigDecimal itemTotal = BigDecimal.ZERO;
                    try {
                        for (String input : inputVal) {
                            if (!input.isEmpty()) {
                                BigDecimal item = new BigDecimal(input);
                                if (item.signum() < 0) {
                                    throw new IllegalArgumentException(getString(R.string.negative_amount));
                                }
                                itemTotal = itemTotal.add(item);
                            }
                        }
                        BigDecimal payment = BillCalculator.dinerTotal(itemTotal, sharedCharge);
                        paymentText.setText(currencyFormat.format(payment));
                    } catch (IllegalArgumentException exception) {
                        paymentText.setText("");
                        paymentText.setError(exception.getMessage());
                    }
                }
            });
        }
    }

}
