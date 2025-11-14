// GameActivity.java
package com.example.game2048;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GestureDetectorCompat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Stack;

public class GameActivity extends AppCompatActivity implements GestureDetector.OnGestureListener {
    private int gridSize;
    private int[][] grid;
    private TextView[][] tileViews;
    private int score = 0;
    private TextView scoreTextView;
    private GestureDetectorCompat gestureDetector;
    private Stack<GameState> undoStack;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        gridSize = getIntent().getIntExtra("gridSize", 4);

        if (gridSize == 4) {
            setContentView(R.layout.activity_game_4x4);
        } else {
            setContentView(R.layout.activity_game_6x6);
        }

        dbHelper = new DatabaseHelper(this);

        grid = new int[gridSize][gridSize];
        tileViews = new TextView[gridSize][gridSize];
        undoStack = new Stack<>();

        scoreTextView = findViewById(R.id.score_text);

        // Initialize tile views
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                String tileId = "tile_" + i + "_" + j;
                int resId = getResources().getIdentifier(tileId, "id", getPackageName());
                tileViews[i][j] = findViewById(resId);
            }
        }

        // Initialize undo button
        Button undoButton = findViewById(R.id.undo_button);
        undoButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                undoMove();
            }
        });

        gestureDetector = new GestureDetectorCompat(this, this);

        startNewGame();
    }

    private void startNewGame() {
        // Clear the grid
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                grid[i][j] = 0;
            }
        }

        score = 0;
        updateScore();

        // Add two random tiles
        addRandomTile();
        addRandomTile();

        updateUI();

        // Clear undo stack
        undoStack.clear();

        // Save initial state for first undo
        saveGameState();
    }

    private void addRandomTile() {
        List<int[]> emptyCells = new ArrayList<>();

        // Find all empty cells
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                if (grid[i][j] == 0) {
                    emptyCells.add(new int[]{i, j});
                }
            }
        }

        if (emptyCells.isEmpty()) {
            return;
        }

        // Randomly select an empty cell
        Random random = new Random();
        int[] cell = emptyCells.get(random.nextInt(emptyCells.size()));

        // 90% chance for 2, 10% chance for 4
        grid[cell[0]][cell[1]] = random.nextFloat() < 0.9f ? 2 : 4;
    }

    private void updateUI() {
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                TextView tileView = tileViews[i][j];
                int value = grid[i][j];

                if (value == 0) {
                    tileView.setText("");
                    tileView.setBackgroundResource(R.drawable.tile_0);
                } else {
                    tileView.setText(String.valueOf(value));

                    // Set background color based on value
                    int colorId = getResources().getIdentifier("tile_" + value, "drawable", getPackageName());
                    if (colorId != 0) {
                        tileView.setBackgroundResource(colorId);
                    } else {
                        tileView.setBackgroundResource(R.drawable.tile_default);
                    }

                    // Adjust text size for larger numbers
                    if (value < 100) {
                        tileView.setTextSize(24);
                    } else if (value < 1000) {
                        tileView.setTextSize(20);
                    } else {
                        tileView.setTextSize(16);
                    }
                }
            }
        }
    }

    private void updateScore() {
        scoreTextView.setText("Score: " + score);
    }

    private boolean moveUp() {
        boolean moved = false;

        for (int j = 0; j < gridSize; j++) {
            for (int i = 1; i < gridSize; i++) {
                if (grid[i][j] != 0) {
                    int row = i;
                    while (row > 0 && grid[row - 1][j] == 0) {
                        grid[row - 1][j] = grid[row][j];
                        grid[row][j] = 0;
                        row--;
                        moved = true;
                    }

                    if (row > 0 && grid[row - 1][j] == grid[row][j]) {
                        grid[row - 1][j] *= 2;
                        score += grid[row - 1][j];
                        grid[row][j] = 0;
                        moved = true;
                    }
                }
            }
        }

        return moved;
    }

    private boolean moveDown() {
        boolean moved = false;

        for (int j = 0; j < gridSize; j++) {
            for (int i = gridSize - 2; i >= 0; i--) {
                if (grid[i][j] != 0) {
                    int row = i;
                    while (row < gridSize - 1 && grid[row + 1][j] == 0) {
                        grid[row + 1][j] = grid[row][j];
                        grid[row][j] = 0;
                        row++;
                        moved = true;
                    }

                    if (row < gridSize - 1 && grid[row + 1][j] == grid[row][j]) {
                        grid[row + 1][j] *= 2;
                        score += grid[row + 1][j];
                        grid[row][j] = 0;
                        moved = true;
                    }
                }
            }
        }

        return moved;
    }

    private boolean moveLeft() {
        boolean moved = false;

        for (int i = 0; i < gridSize; i++) {
            for (int j = 1; j < gridSize; j++) {
                if (grid[i][j] != 0) {
                    int col = j;
                    while (col > 0 && grid[i][col - 1] == 0) {
                        grid[i][col - 1] = grid[i][col];
                        grid[i][col] = 0;
                        col--;
                        moved = true;
                    }

                    if (col > 0 && grid[i][col - 1] == grid[i][col]) {
                        grid[i][col - 1] *= 2;
                        score += grid[i][col - 1];
                        grid[i][col] = 0;
                        moved = true;
                    }
                }
            }
        }

        return moved;
    }

    private boolean moveRight() {
        boolean moved = false;

        for (int i = 0; i < gridSize; i++) {
            for (int j = gridSize - 2; j >= 0; j--) {
                if (grid[i][j] != 0) {
                    int col = j;
                    while (col < gridSize - 1 && grid[i][col + 1] == 0) {
                        grid[i][col + 1] = grid[i][col];
                        grid[i][col] = 0;
                        col++;
                        moved = true;
                    }

                    if (col < gridSize - 1 && grid[i][col + 1] == grid[i][col]) {
                        grid[i][col + 1] *= 2;
                        score += grid[i][col + 1];
                        grid[i][col] = 0;
                        moved = true;
                    }
                }
            }
        }

        return moved;
    }

    private void saveGameState() {
        int[][] gridCopy = new int[gridSize][gridSize];
        for (int i = 0; i < gridSize; i++) {
            System.arraycopy(grid[i], 0, gridCopy[i], 0, gridSize);
        }
        undoStack.push(new GameState(gridCopy, score));
    }

    private void undoMove() {
        if (undoStack.isEmpty()) {
            Toast.makeText(this, "No moves to undo", Toast.LENGTH_SHORT).show();
            return;
        }

        GameState previousState = undoStack.pop();
        grid = previousState.grid;
        score = previousState.score;

        updateUI();
        updateScore();
    }

    private boolean isGameOver() {
        // Check if there are any empty cells
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                if (grid[i][j] == 0) {
                    return false;
                }
            }
        }

        // Check if there are any adjacent cells with the same value
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                if (j < gridSize - 1 && grid[i][j] == grid[i][j + 1]) {
                    return false;
                }
                if (i < gridSize - 1 && grid[i][j] == grid[i + 1][j]) {
                    return false;
                }
            }
        }

        return true;
    }

    private void saveGameToHistory() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_GRID_SIZE, gridSize);
        values.put(DatabaseHelper.COLUMN_SCORE, score);
        values.put(DatabaseHelper.COLUMN_DATE, new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));

        db.insert(DatabaseHelper.TABLE_HISTORY, null, values);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        gestureDetector.onTouchEvent(event);
        return super.onTouchEvent(event);
    }

    @Override
    public boolean onDown(MotionEvent e) {
        return true;
    }

    @Override
    public void onShowPress(MotionEvent e) {
    }

    @Override
    public boolean onSingleTapUp(MotionEvent e) {
        return false;
    }

    @Override
    public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
        return false;
    }

    @Override
    public void onLongPress(MotionEvent e) {
    }

    @Override
    public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
        if (e1 == null || e2 == null) {
            return false;
        }

        float diffX = e2.getX() - e1.getX();
        float diffY = e2.getY() - e1.getY();

        boolean moved = false;

        // Save the current state before making a move
        saveGameState();

        if (Math.abs(diffX) > Math.abs(diffY)) {
            // Horizontal swipe
            if (Math.abs(diffX) > 100 && Math.abs(velocityX) > 100) {
                if (diffX > 0) {
                    // Right swipe
                    moved = moveRight();
                } else {
                    // Left swipe
                    moved = moveLeft();
                }
            }
        } else {
            // Vertical swipe
            if (Math.abs(diffY) > 100 && Math.abs(velocityY) > 100) {
                if (diffY > 0) {
                    // Down swipe
                    moved = moveDown();
                } else {
                    // Up swipe
                    moved = moveUp();
                }
            }
        }

        if (moved) {
            addRandomTile();
            updateUI();
            updateScore();

            if (isGameOver()) {
                Toast.makeText(this, "Game Over! Your score: " + score, Toast.LENGTH_LONG).show();
                saveGameToHistory();
            }
        } else {
            // If no move was made, remove the saved state to prevent an unnecessary undo step
            if (!undoStack.isEmpty()) {
                undoStack.pop();
            }
        }

        return true;
    }

    private static class GameState {
        int[][] grid;
        int score;

        GameState(int[][] grid, int score) {
            this.grid = new int[grid.length][grid[0].length];
            for (int i = 0; i < grid.length; i++) {
                System.arraycopy(grid[i], 0, this.grid[i], 0, grid[i].length);
            }
            this.score = score;
        }
    }
}