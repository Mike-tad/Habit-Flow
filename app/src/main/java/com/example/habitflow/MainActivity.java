package com.example.habitflow;

import com.google.android.material.button.MaterialButton;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // --- CHART VARIABLES ---
    private LinearLayout[] chartBars = new LinearLayout[7];

    // --- CALENDAR VARIABLES ---
    private RecyclerView rvCalendar;
    private TextView tvDateHeader;
    private Calendar selectedDate = Calendar.getInstance();
    private List<Calendar> calendarList = new ArrayList<>();
    private CalendarAdapter calendarAdapter;

    // --- FREQUENCY VARIABLES ---
    private MaterialButton btnFreqDaily, btnFreqCustom;
    private LinearLayout daysRow;
    private boolean isDailyMode = true;
    private boolean[] selectedDays = new boolean[7];

    // --- UI VIEWS ---
    private View layoutHome, layoutProfile, layoutAddHabit;
    private ImageView navHome, navProfile;
    private View fabAdd;
    private ImageView btnCloseAdd;
    private Button btnCancel, btnCreate;
    private EditText etHabitName;
    private RecyclerView rvHabits;
    private LinearLayout colorRow, priorityRow;

    // --- STREAK VIEW ---
    private TextView tvStreak;

    // --- DATA ---
    private HabitAdapter adapter;
    private List<HabitModel> allHabitsList;
    private List<HabitModel> displayedHabitsList;
    private int selectedColor = Color.parseColor("#E0F2F1");
    private int selectedPriority = 4;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeViews();

        allHabitsList = new ArrayList<>();
        displayedHabitsList = new ArrayList<>();

        loadHabits();
        setupSelectionListeners();
        setupFrequencyListeners();
        setupListeners();
        setupRecyclerView();
        setupCalendar();

        validateStreakOnStart();
        updateStreakUI();
    }

    private void initializeViews() {
        rvCalendar = findViewById(R.id.rvCalendar);
        tvDateHeader = findViewById(R.id.tvDateHeader);

        btnFreqDaily = findViewById(R.id.btnFreqDaily);
        btnFreqCustom = findViewById(R.id.btnFreqCustom);
        daysRow = findViewById(R.id.daysRow);
        layoutHome = findViewById(R.id.layoutHome);
        layoutProfile = findViewById(R.id.layoutProfile);
        layoutAddHabit = findViewById(R.id.layoutAddHabit);
        navHome = findViewById(R.id.navHome);
        navProfile = findViewById(R.id.navProfile);
        fabAdd = findViewById(R.id.fabAdd);
        btnCloseAdd = findViewById(R.id.btnCloseAdd);
        btnCancel = findViewById(R.id.btnCancel);
        btnCreate = findViewById(R.id.btnCreate);
        etHabitName = findViewById(R.id.etHabitName);
        rvHabits = findViewById(R.id.rvHabits);
        colorRow = findViewById(R.id.colorRow);
        priorityRow = findViewById(R.id.priorityRow);
        tvStreak = findViewById(R.id.tvStreak);

        chartBars[0] = findViewById(R.id.bar1);
        chartBars[1] = findViewById(R.id.bar2);
        chartBars[2] = findViewById(R.id.bar3);
        chartBars[3] = findViewById(R.id.bar4);
        chartBars[4] = findViewById(R.id.bar5);
        chartBars[5] = findViewById(R.id.bar6);
        chartBars[6] = findViewById(R.id.bar7);
    }

    // =========================================================
    // HELPER: DATE KEY GENERATOR
    // =========================================================
    private String getDateKey(Calendar cal) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(cal.getTime());
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    // =========================================================
    // CHART LOGIC
    // =========================================================
    private void saveDailyStats() {
        if (displayedHabitsList.isEmpty()) return;
        String dateKey = getDateKey(selectedDate);

        int completedCount = 0;
        for (HabitModel h : displayedHabitsList) {
            if (h.completedDates.contains(dateKey)) completedCount++;
        }

        int percentage = (int) (((float)completedCount / displayedHabitsList.size()) * 100);

        SharedPreferences prefs = getSharedPreferences("HabitStats", MODE_PRIVATE);
        prefs.edit().putInt("stats_" + dateKey, percentage).apply();
    }

    private void updateChart() {
        SharedPreferences prefs = getSharedPreferences("HabitStats", MODE_PRIVATE);
        SimpleDateFormat sdfDay = new SimpleDateFormat("EE", Locale.getDefault());

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);

        for (int i = 0; i < 7; i++) {
            String dateKey = "stats_" + getDateKey(cal);
            int percentage = prefs.getInt(dateKey, 0);
            String dayName = sdfDay.format(cal.getTime()).substring(0, 1);

            LinearLayout barContainer = chartBars[i];
            View barView = barContainer.getChildAt(0);
            TextView tvDay = (TextView) barContainer.getChildAt(1);

            tvDay.setText(dayName);

            float density = getResources().getDisplayMetrics().density;
            int heightDp = (int) ((percentage / 100.0) * 80);
            if (heightDp < 5) heightDp = 5;

            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) barView.getLayoutParams();
            params.height = (int) (heightDp * density);
            barView.setLayoutParams(params);

            if (percentage == 100) {
                barView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#22C55E")));
            } else if (percentage > 0) {
                barView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#3B82F6")));
            } else {
                barView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#E0E0E0")));
            }
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
    }

    // =========================================================
    // STREAK LOGIC
    // =========================================================

    private void validateStreakOnStart() {
        SharedPreferences prefs = getSharedPreferences("HabitData", MODE_PRIVATE);
        long lastCompletionTime = prefs.getLong("last_streak_date", 0);

        if (lastCompletionTime == 0) return;

        Calendar lastDate = Calendar.getInstance();
        lastDate.setTimeInMillis(lastCompletionTime);
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);

        if (lastDate.get(Calendar.DAY_OF_YEAR) < yesterday.get(Calendar.DAY_OF_YEAR) &&
                lastDate.get(Calendar.YEAR) <= yesterday.get(Calendar.YEAR)) {
            prefs.edit().putInt("current_streak", 0).apply();
        }
    }

    private void checkAndUpdateStreak() {
        if (!isSameDay(selectedDate, Calendar.getInstance())) return;

        saveDailyStats(); // Save chart stats

        boolean allDone = !displayedHabitsList.isEmpty();
        String todayKey = getDateKey(Calendar.getInstance());

        for (HabitModel habit : displayedHabitsList) {
            if (!habit.completedDates.contains(todayKey)) {
                allDone = false;
                break;
            }
        }

        SharedPreferences prefs = getSharedPreferences("HabitData", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        int currentStreak = prefs.getInt("current_streak", 0);
        long lastCompletionTime = prefs.getLong("last_streak_date", 0);

        Calendar lastDate = Calendar.getInstance();
        lastDate.setTimeInMillis(lastCompletionTime);
        Calendar today = Calendar.getInstance();

        if (allDone) {
            if (!isSameDay(lastDate, today)) {
                currentStreak++;
                editor.putInt("current_streak", currentStreak);
                editor.putLong("last_streak_date", System.currentTimeMillis());
                editor.apply();
                Toast.makeText(this, "Streak Increased! 🔥", Toast.LENGTH_SHORT).show();
            }
        }
        updateStreakUI();
    }

    private void updateStreakUI() {
        SharedPreferences prefs = getSharedPreferences("HabitData", MODE_PRIVATE);
        int streak = prefs.getInt("current_streak", 0);
        if (tvStreak != null) {
            tvStreak.setText("Your progress streak is " + streak + "\ndays 🔥");
        }
    }

    // =========================================================
    // CALENDAR LOGIC
    // =========================================================

    private void setupCalendar() {
        calendarList.clear();
        Calendar start = Calendar.getInstance();
        start.add(Calendar.MONTH, -6);

        int todayIndex = 0;
        for (int i = 0; i < 365; i++) {
            Calendar cal = (Calendar) start.clone();
            cal.add(Calendar.DAY_OF_YEAR, i);
            calendarList.add(cal);
            if (isSameDay(cal, Calendar.getInstance())) {
                todayIndex = i;
            }
        }

        calendarAdapter = new CalendarAdapter(calendarList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        rvCalendar.setLayoutManager(layoutManager);
        rvCalendar.setAdapter(calendarAdapter);
        layoutManager.scrollToPositionWithOffset(todayIndex - 2, 0);

        updateHeaderDate();
        filterHabitsByDate();
    }

    private void updateHeaderDate() {
        SimpleDateFormat headerFormat = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault());
        tvDateHeader.setText(headerFormat.format(selectedDate.getTime()));
    }

    private class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder> {
        private List<Calendar> dates;
        public CalendarAdapter(List<Calendar> dates) { this.dates = dates; }

        @NonNull
        @Override
        public CalendarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
            return new CalendarViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull CalendarViewHolder holder, int position) {
            Calendar date = dates.get(position);
            SimpleDateFormat dayNameFormat = new SimpleDateFormat("EEE", Locale.getDefault());
            holder.tvDayName.setText(dayNameFormat.format(date.getTime()));
            holder.tvDayNum.setText(String.valueOf(date.get(Calendar.DAY_OF_MONTH)));

            boolean isSelected = isSameDay(date, selectedDate);
            boolean isToday = isSameDay(date, Calendar.getInstance());

            if (isSelected) {
                holder.tvDayNum.setBackgroundResource(R.drawable.circle_blue_bg);
                holder.tvDayNum.setTextColor(Color.WHITE);
                holder.tvDayName.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.brand_blue));
            } else if (isToday) {
                holder.tvDayNum.setBackground(null);
                holder.tvDayNum.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.brand_blue));
                holder.tvDayName.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.brand_blue));
            } else {
                holder.tvDayNum.setBackground(null);
                holder.tvDayNum.setTextColor(Color.parseColor("#1D1D1D"));
                holder.tvDayName.setTextColor(Color.parseColor("#8A8A8A"));
            }

            holder.itemView.setOnClickListener(v -> {
                selectedDate = (Calendar) date.clone();
                notifyDataSetChanged();
                updateHeaderDate();
                filterHabitsByDate();
            });
        }

        @Override
        public int getItemCount() { return dates.size(); }

        class CalendarViewHolder extends RecyclerView.ViewHolder {
            TextView tvDayName, tvDayNum;
            public CalendarViewHolder(@NonNull View itemView) {
                super(itemView);
                tvDayName = itemView.findViewById(R.id.tvDayName);
                tvDayNum = itemView.findViewById(R.id.tvDayNum);
            }
        }
    }

    private void filterHabitsByDate() {
        displayedHabitsList.clear();
        int dayOfWeek = selectedDate.get(Calendar.DAY_OF_WEEK);
        int arrayIndex = 0;
        if (dayOfWeek == Calendar.MONDAY) arrayIndex = 0;
        else if (dayOfWeek == Calendar.TUESDAY) arrayIndex = 1;
        else if (dayOfWeek == Calendar.WEDNESDAY) arrayIndex = 2;
        else if (dayOfWeek == Calendar.THURSDAY) arrayIndex = 3;
        else if (dayOfWeek == Calendar.FRIDAY) arrayIndex = 4;
        else if (dayOfWeek == Calendar.SATURDAY) arrayIndex = 5;
        else if (dayOfWeek == Calendar.SUNDAY) arrayIndex = 6;

        for (HabitModel habit : allHabitsList) {
            if (habit.frequency != null && habit.frequency.length > arrayIndex) {
                if (habit.frequency[arrayIndex]) {
                    displayedHabitsList.add(habit);
                }
            }
        }
        Collections.sort(displayedHabitsList, Comparator.comparingInt(h -> h.priority));
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    // --- SETUP LISTENERS ---
    private void setupSelectionListeners() {
        for (int i = 0; i < colorRow.getChildCount(); i++) {
            View cardView = colorRow.getChildAt(i);
            cardView.setOnClickListener(v -> {
                if (v instanceof androidx.cardview.widget.CardView) {
                    selectedColor = ((androidx.cardview.widget.CardView) v).getCardBackgroundColor().getDefaultColor();
                }
                for (int j = 0; j < colorRow.getChildCount(); j++) {
                    View sibling = colorRow.getChildAt(j);
                    if (sibling == v) { sibling.setScaleX(1.3f); sibling.setScaleY(1.3f); sibling.setAlpha(1.0f); }
                    else { sibling.setScaleX(1.0f); sibling.setScaleY(1.0f); sibling.setAlpha(0.4f); }
                }
            });
        }
        for (int i = 0; i < priorityRow.getChildCount(); i++) {
            View child = priorityRow.getChildAt(i);
            if (child instanceof Button) {
                Button btn = (Button) child;
                btn.setOnClickListener(v -> {
                    try { selectedPriority = Integer.parseInt(btn.getText().toString()); }
                    catch (NumberFormatException e) { selectedPriority = 4; }
                    for (int j = 0; j < priorityRow.getChildCount(); j++) {
                        View sibling = priorityRow.getChildAt(j);
                        if (sibling instanceof Button) {
                            Button siblingBtn = (Button) sibling;
                            if (siblingBtn == v) {
                                siblingBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#3B82F6")));
                                siblingBtn.setTextColor(Color.WHITE);
                            } else {
                                siblingBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#E0E0E0")));
                                siblingBtn.setTextColor(Color.BLACK);
                            }
                        }
                    }
                });
            }
        }
    }

    private void setupFrequencyListeners() {
        btnFreqDaily.setOnClickListener(v -> { isDailyMode = true; updateFrequencyUI(); });
        btnFreqCustom.setOnClickListener(v -> { isDailyMode = false; updateFrequencyUI(); });
        for (int i = 0; i < daysRow.getChildCount(); i++) {
            final int index = i;
            View dayView = daysRow.getChildAt(i);
            dayView.setOnClickListener(v -> {
                if (!isDailyMode) {
                    selectedDays[index] = !selectedDays[index];
                    updateDayView(dayView, selectedDays[index]);
                }
            });
        }
        updateFrequencyUI();
    }

    private void updateFrequencyUI() {
        if (isDailyMode) {
            btnFreqDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#3B82F6")));
            btnFreqDaily.setTextColor(Color.parseColor("#3B82F6"));
            btnFreqDaily.setBackgroundColor(Color.parseColor("#E3F2FD"));
            btnFreqCustom.setBackgroundColor(Color.parseColor("#F3F4F6"));
            btnFreqCustom.setTextColor(Color.parseColor("#8A8A8A"));
            for (int i = 0; i < 7; i++) {
                selectedDays[i] = true;
                View day = daysRow.getChildAt(i);
                updateDayView(day, true);
                day.setAlpha(0.5f); day.setEnabled(false);
            }
        } else {
            btnFreqCustom.setBackgroundColor(Color.parseColor("#E3F2FD"));
            btnFreqCustom.setTextColor(Color.parseColor("#3B82F6"));
            btnFreqDaily.setStrokeColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#E0E0E0")));
            btnFreqDaily.setTextColor(Color.BLACK);
            btnFreqDaily.setBackgroundColor(Color.WHITE);
            for (int i = 0; i < 7; i++) {
                View day = daysRow.getChildAt(i);
                day.setAlpha(1.0f); day.setEnabled(true);
                updateDayView(day, selectedDays[i]);
            }
        }
    }

    private void updateDayView(View view, boolean isSelected) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            if (isSelected) {
                tv.setBackgroundResource(R.drawable.circle_day_selected);
                tv.setTextColor(Color.WHITE);
            } else {
                tv.setBackgroundResource(R.drawable.circle_day_unselected);
                tv.setTextColor(Color.parseColor("#8A8A8A"));
            }
        }
    }

    private void setupListeners() {
        navHome.setOnClickListener(v -> {
            layoutHome.setVisibility(View.VISIBLE); layoutProfile.setVisibility(View.GONE); updateNavColors(true);
            updateStreakUI();
            updateChart();
        });
        navProfile.setOnClickListener(v -> {
            layoutHome.setVisibility(View.GONE); layoutProfile.setVisibility(View.VISIBLE); updateNavColors(false);
            updateStreakUI();
            updateChart();
        });
        fabAdd.setOnClickListener(v -> {
            layoutAddHabit.setVisibility(View.VISIBLE); etHabitName.setText("");
            isDailyMode = true; updateFrequencyUI();
            selectedPriority = 4; selectedColor = Color.parseColor("#E0F2F1");
        });
        View.OnClickListener closeAction = v -> layoutAddHabit.setVisibility(View.GONE);
        btnCloseAdd.setOnClickListener(closeAction);
        btnCancel.setOnClickListener(closeAction);

        btnCreate.setOnClickListener(v -> {
            String habitName = etHabitName.getText().toString().trim();
            if (!habitName.isEmpty()) {
                boolean[] freqForThisHabit = selectedDays.clone();
                // New Habits start with empty list of completed dates
                HabitModel newHabit = new HabitModel(habitName, "0%", selectedColor, selectedPriority, new ArrayList<>(), freqForThisHabit);
                allHabitsList.add(newHabit);
                saveHabits();
                filterHabitsByDate();
                saveDailyStats();
                Toast.makeText(MainActivity.this, "Habit created!", Toast.LENGTH_SHORT).show();
                layoutAddHabit.setVisibility(View.GONE);
            } else {
                Toast.makeText(MainActivity.this, "Please enter a name", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateNavColors(boolean isHomeSelected) {
        int activeColor = ContextCompat.getColor(this, R.color.brand_blue);
        int inactiveColor = ContextCompat.getColor(this, android.R.color.darker_gray);
        if (isHomeSelected) {
            navHome.setColorFilter(activeColor); navProfile.setColorFilter(inactiveColor);
        } else {
            navHome.setColorFilter(inactiveColor); navProfile.setColorFilter(activeColor);
        }
    }

    private void saveHabits() {
        SharedPreferences sharedPreferences = getSharedPreferences("HabitData", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        JSONArray jsonArray = new JSONArray();
        for (HabitModel habit : allHabitsList) {
            try {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("title", habit.title);
                jsonObject.put("progress", habit.progress);
                jsonObject.put("color", habit.color);
                jsonObject.put("priority", habit.priority);

                // Save List of Dates
                JSONArray datesArray = new JSONArray();
                for(String date : habit.completedDates) {
                    datesArray.put(date);
                }
                jsonObject.put("completedDates", datesArray);

                JSONArray freqArray = new JSONArray();
                for (boolean b : habit.frequency) freqArray.put(b);
                jsonObject.put("frequency", freqArray);
                jsonArray.put(jsonObject);
            } catch (JSONException e) { e.printStackTrace(); }
        }
        editor.putString("habit_list_json", jsonArray.toString());
        editor.apply();
    }

    private void loadHabits() {
        allHabitsList.clear();
        SharedPreferences sharedPreferences = getSharedPreferences("HabitData", MODE_PRIVATE);
        String jsonString = sharedPreferences.getString("habit_list_json", "[]");
        try {
            JSONArray jsonArray = new JSONArray(jsonString);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                String title = jsonObject.getString("title");
                String progress = jsonObject.getString("progress");
                int color = jsonObject.optInt("color", Color.parseColor("#E0F2F1"));
                int priority = jsonObject.optInt("priority", 4);

                List<String> completedDates = new ArrayList<>();
                JSONArray datesArray = jsonObject.optJSONArray("completedDates");
                if(datesArray != null) {
                    for(int k=0; k<datesArray.length(); k++) {
                        completedDates.add(datesArray.getString(k));
                    }
                }
                else if (jsonObject.has("isCompleted") && jsonObject.optBoolean("isCompleted")) {
                    completedDates.add(getDateKey(Calendar.getInstance()));
                }

                boolean[] freq = new boolean[7];
                JSONArray freqArray = jsonObject.optJSONArray("frequency");
                if (freqArray != null) {
                    for (int j = 0; j < 7; j++) freq[j] = freqArray.getBoolean(j);
                } else {
                    for (int j = 0; j < 7; j++) freq[j] = true;
                }
                allHabitsList.add(new HabitModel(title, progress, color, priority, completedDates, freq));
            }
        } catch (JSONException e) { e.printStackTrace(); }
    }

    private void setupRecyclerView() {
        rvHabits.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HabitAdapter(displayedHabitsList);
        rvHabits.setAdapter(adapter);
    }

    // =========================================================
    // UPDATED ADAPTER LOGIC
    // =========================================================
    private class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.HabitViewHolder> {
        private List<HabitModel> list;
        public HabitAdapter(List<HabitModel> list) { this.list = list; }
        @NonNull
        @Override
        public HabitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_habit, parent, false);
            return new HabitViewHolder(view);
        }
        @Override
        public void onBindViewHolder(@NonNull HabitViewHolder holder, int position) {
            HabitModel habit = list.get(position);
            holder.tvTitle.setText(habit.title);
            holder.tvProgress.setText(habit.progress);

            String selectedDateKey = getDateKey(selectedDate);
            String todayKey = getDateKey(Calendar.getInstance());

            boolean isCompletedOnThisDay = habit.completedDates.contains(selectedDateKey);
            boolean isDaySelectable = selectedDateKey.equals(todayKey);


            holder.cbHabit.setOnCheckedChangeListener(null);
            holder.cbHabit.setChecked(isCompletedOnThisDay);
            holder.cbHabit.setEnabled(isDaySelectable);
            holder.itemView.setAlpha(isDaySelectable ? 1.0f : 0.6f);

            // 4. Color Styling
            if (isCompletedOnThisDay) {
                holder.backgroundLayout.setBackgroundColor(Color.parseColor("#E0E0E0"));
                holder.tvTitle.setTextColor(Color.GRAY);
                holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                holder.tvProgress.setTextColor(Color.GRAY);
                holder.cbHabit.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.GRAY));
            } else {
                int pastelColor = Color.argb(50, Color.red(habit.color), Color.green(habit.color), Color.blue(habit.color));
                holder.backgroundLayout.setBackgroundColor(pastelColor);
                holder.tvTitle.setTextColor(Color.parseColor("#1D1D1D"));
                holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & (~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG));
                holder.tvProgress.setTextColor(Color.parseColor("#1D1D1D"));
                holder.cbHabit.setButtonTintList(android.content.res.ColorStateList.valueOf(habit.color));
            }

            // 5. Click Listener (Only works if Enabled)
            holder.cbHabit.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    habit.completedDates.add(selectedDateKey);
                    habit.progress = "100%";
                } else {
                    habit.completedDates.remove(selectedDateKey);
                    habit.progress = "0%";
                }

                saveHabits();
                notifyItemChanged(position);
                checkAndUpdateStreak();
            });
        }
        @Override
        public int getItemCount() { return list.size(); }
        class HabitViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvProgress;
            View backgroundLayout;
            android.widget.CheckBox cbHabit;
            public HabitViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvHabitTitle);
                tvProgress = itemView.findViewById(R.id.tvHabitProgress);
                backgroundLayout = itemView.findViewById(R.id.habitBackground);
                cbHabit = itemView.findViewById(R.id.cbHabit);
            }
        }
    }

    private static class HabitModel {
        String title;
        String progress;
        int color;
        int priority;
        List<String> completedDates;
        boolean[] frequency;

        HabitModel(String title, String progress, int color, int priority, List<String> completedDates, boolean[] frequency) {
            this.title = title;
            this.progress = progress;
            this.color = color;
            this.priority = priority;
            this.completedDates = completedDates;
            this.frequency = frequency;
        }
    }
}