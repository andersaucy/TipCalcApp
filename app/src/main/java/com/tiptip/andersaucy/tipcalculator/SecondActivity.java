package com.tiptip.andersaucy.tipcalculator;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

public class SecondActivity extends AppCompatActivity {
    private final List<EditText> personInputs = new ArrayList<>();
    private final NumberFormat money = NumberFormat.getCurrencyInstance();
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal tipPercent;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);

        try {
            subtotal = new BigDecimal(getIntent().getStringExtra(MainActivity.EXTRA_SUBTOTAL));
            tax = new BigDecimal(getIntent().getStringExtra(MainActivity.EXTRA_TAX));
            tipPercent = new BigDecimal(getIntent().getStringExtra(MainActivity.EXTRA_TIP_PERCENT));
            int people = getIntent().getIntExtra(MainActivity.EXTRA_PEOPLE, 0);
            if (people < 1 || people > 12) throw new IllegalArgumentException();

            ((TextView) findViewById(R.id.billSummary)).setText(getString(
                    R.string.bill_summary_values, money.format(subtotal), money.format(tax),
                    tipPercent.stripTrailingZeros().toPlainString()));
            LinearLayout container = findViewById(R.id.personSubtotalInputs);
            BigDecimal[] equalOrders = ReceiptSplitCalculator.equalOrders(subtotal, people);
            for (int i = 0; i < people; i++) addPersonInput(container, i, equalOrders[i]);
            findViewById(R.id.addBtn).setOnClickListener(v -> calculate());
            findViewById(R.id.equalSplitBtn).setOnClickListener(v -> useEqualSplit());
            calculate();
        } catch (Exception error) {
            finish();
        }
    }

    private void addPersonInput(LinearLayout container, int index, BigDecimal initialValue) {
        float density = getResources().getDisplayMetrics().density;
        TextInputLayout wrapper = new TextInputLayout(this, null,
                com.google.android.material.R.attr.textInputOutlinedStyle);
        wrapper.setHint(getString(R.string.person_order_subtotal, (char) ('A' + index)));
        wrapper.setPrefixText(getString(R.string.currency_prefix));
        wrapper.setBoxCornerRadii(8 * density, 8 * density, 8 * density, 8 * density);
        wrapper.setBoxStrokeColor(getColor(R.color.money_line_strong));
        if (index > 0) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = (int) (6 * density);
            wrapper.setLayoutParams(params);
        }
        TextInputEditText input = new TextInputEditText(wrapper.getContext());
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setMinHeight((int) (48 * density));
        input.setTextSize(14);
        input.setPadding(input.getPaddingLeft(), (int) (8 * density),
                input.getPaddingRight(), (int) (8 * density));
        input.setText(initialValue.toPlainString());
        wrapper.addView(input, new TextInputLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        personInputs.add(input);
        container.addView(wrapper);
    }

    private void calculate() {
        TextView output = findViewById(R.id.payAmount);
        TextView errorText = findViewById(R.id.splitError);
        try {
            BigDecimal[] orders = new BigDecimal[personInputs.size()];
            BigDecimal enteredTotal = BigDecimal.ZERO;
            for (int i = 0; i < personInputs.size(); i++) {
                String raw = personInputs.get(i).getText().toString().trim();
                orders[i] = raw.isEmpty() ? BigDecimal.ZERO : new BigDecimal(raw);
                if (orders[i].signum() < 0) throw new IllegalArgumentException(getString(R.string.negative_amount));
                enteredTotal = enteredTotal.add(orders[i]);
            }
            if (enteredTotal.subtract(subtotal).abs().compareTo(new BigDecimal("0.01")) > 0) {
                throw new IllegalArgumentException(getString(R.string.orders_must_match,
                        money.format(enteredTotal), money.format(subtotal)));
            }

            ReceiptSplitCalculator.Split split = ReceiptSplitCalculator.split(
                    subtotal, tax, tipPercent, orders);
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < split.totals.length; i++) {
                if (i > 0) result.append("\n\n");
                result.append(getString(R.string.person_total_line, (char) ('A' + i),
                                money.format(split.totals[i])))
                        .append('\n')
                        .append(getString(R.string.person_breakdown_line,
                                money.format(split.orders[i]), money.format(split.tax[i]),
                                money.format(split.tip[i])));
            }
            output.setError(null);
            output.setText(result.toString());
            errorText.setText("");
            errorText.setVisibility(View.GONE);
        } catch (Exception error) {
            output.setText("");
            String message = error.getMessage();
            errorText.setText(message == null ? getString(R.string.review_person_orders) : message);
            errorText.setVisibility(View.VISIBLE);
        }
    }

    private void useEqualSplit() {
        BigDecimal[] equalOrders = ReceiptSplitCalculator.equalOrders(subtotal, personInputs.size());
        for (int i = 0; i < personInputs.size(); i++) {
            personInputs.get(i).setText(equalOrders[i].toPlainString());
        }
        calculate();
    }
}
