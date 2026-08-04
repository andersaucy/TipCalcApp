package com.tiptip.andersaucy.tipcalculator;

import android.graphics.Color;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.math.BigDecimal;
import java.text.NumberFormat;

public class SecondActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);

        final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();

        if (getIntent().hasExtra("com.tiptip.andersaucy.tipcalculator.ADD")){

            EditText addText = (EditText) findViewById(R.id.addText);
            addText.setKeyListener(null);
            addText.setTextColor(Color.rgb(133, 187, 101));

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

                    final String[] inputVal = {a1Text.getText().toString(),
                                                a2Text.getText().toString(),
                                                a3Text.getText().toString(),
                                                a4Text.getText().toString()};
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
                        paymentText.setTextColor(Color.rgb(72, 133, 42));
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
