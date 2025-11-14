package com.example.game2048;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import androidx.appcompat.app.AppCompatActivity;

public class HistoryActivity extends AppCompatActivity {
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        dbHelper = new DatabaseHelper(this);

        ListView listView = findViewById(R.id.history_list);

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                DatabaseHelper.COLUMN_ID,
                DatabaseHelper.COLUMN_GRID_SIZE,
                DatabaseHelper.COLUMN_SCORE,
                DatabaseHelper.COLUMN_DATE
        };

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_HISTORY,
                projection,
                null,
                null,
                null,
                null,
                DatabaseHelper.COLUMN_DATE + " DESC"
        );

        String[] fromColumns = {
                DatabaseHelper.COLUMN_GRID_SIZE,
                DatabaseHelper.COLUMN_SCORE,
                DatabaseHelper.COLUMN_DATE
        };

        int[] toViews = {
                R.id.text_grid_size,
                R.id.text_score,
                R.id.text_date
        };

        SimpleCursorAdapter adapter = new SimpleCursorAdapter(
                this,
                R.layout.history_list_item,
                cursor,
                fromColumns,
                toViews,
                0
        );

        listView.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }
}