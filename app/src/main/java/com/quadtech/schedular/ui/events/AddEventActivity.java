package com.quadtech.schedular.ui.events;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityAddEventBinding;
import com.quadtech.schedular.notifications.NotificationReceiver;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AddEventActivity extends AppCompatActivity {

    private ActivityAddEventBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private Event currentEvent;
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("MM/dd/yyyy hh:mm a", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    private final List<Category> categories = new ArrayList<>();
    private ArrayAdapter<String> categoryAdapter;
    private Integer selectedCategoryId = null;
    private final String[] recurrenceValues = {"NONE", "DAILY", "WEEKLY", "MONTHLY"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEventBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.reminder_options, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.reminderSpinner.setAdapter(adapter);

        ArrayAdapter<CharSequence> recurrenceAdapter = ArrayAdapter.createFromResource(this,
            R.array.recurrence_options, android.R.layout.simple_spinner_item);
        recurrenceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.recurrenceSpinner.setAdapter(recurrenceAdapter);

        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(this,
            R.array.priority_options, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.prioritySpinner.setAdapter(priorityAdapter);

        long selectedDate = getIntent().getLongExtra("selectedDate", -1);
        int eventId = getIntent().getIntExtra("eventId", -1);
        String prefillType = getIntent().getStringExtra("prefillType");

        if (eventId != -1) {
            loadEvent(eventId);
        } else if (selectedDate != -1) {
            binding.startDateEditText.setText(dateFormat.format(new Date(selectedDate)));
        }
        applyPrefillType(prefillType);

        setupTypeSelector();
        setupCategorySpinner();

        binding.startDateEditText.setOnClickListener(v -> showDatePicker(binding.startDateEditText));
        binding.endDateEditText.setOnClickListener(v -> showDatePicker(binding.endDateEditText));
        binding.startTimeEditText.setOnClickListener(v -> showTimePicker(binding.startTimeEditText));
        binding.endTimeEditText.setOnClickListener(v -> showTimePicker(binding.endTimeEditText));

        binding.saveButton.setOnClickListener(v -> saveEvent());
    }

    private void styleToolbar() {
        int textColor = ContextCompat.getColor(this, android.R.color.black);
        binding.toolbar.setTitleTextColor(textColor);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.add_event);
        } else {
            binding.toolbar.setTitle(getString(R.string.add_event));
        }
        Drawable overflow = binding.toolbar.getOverflowIcon();
        if (overflow != null) {
            overflow = overflow.mutate();
            overflow.setTint(textColor);
            binding.toolbar.setOverflowIcon(overflow);
        }
        Drawable nav = binding.toolbar.getNavigationIcon();
        if (nav != null) {
            nav = nav.mutate();
            nav.setTint(textColor);
            binding.toolbar.setNavigationIcon(nav);
        }
    }

    private void showDatePicker(final EditText editText) {
        final Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(year, month, dayOfMonth);
            editText.setText(dateFormat.format(calendar.getTime()));
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker(final EditText editText) {
        final Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
            calendar.set(Calendar.MINUTE, minute);
            editText.setText(timeFormat.format(calendar.getTime()));
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
    }

    private void loadEvent(int eventId) {
        executor.execute(() -> {
            currentEvent = db.eventDao().getEventById(eventId);
            runOnUiThread(() -> {
                if (currentEvent != null) {
                    binding.titleEditText.setText(currentEvent.title);
                    if (currentEvent.startDate != null) {
                        Date start = new Date(currentEvent.startDate);
                        binding.startDateEditText.setText(dateFormat.format(start));
                        binding.startTimeEditText.setText(timeFormat.format(start));
                    }
                    if (currentEvent.endDate != null) {
                        Date end = new Date(currentEvent.endDate);
                        binding.endDateEditText.setText(dateFormat.format(end));
                        binding.endTimeEditText.setText(timeFormat.format(end));
                    }
                    binding.locationEditText.setText(currentEvent.location);
                    binding.notesEditText.setText(currentEvent.notes);
                    binding.reminderSpinner.setSelection(currentEvent.reminder);
                    binding.recurrenceSpinner.setSelection(recurrenceIndex(currentEvent.recurrence));
                    binding.prioritySpinner.setSelection(Math.max(0, Math.min(currentEvent.priority, 3)));
                    if ("TASK".equalsIgnoreCase(currentEvent.type)) {
                        binding.radioTask.setChecked(true);
                    } else {
                        binding.radioEvent.setChecked(true);
                    }
                    selectedCategoryId = currentEvent.categoryId;
                    setCategorySelection();
                }
            });
        });
    }

    private void saveEvent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                return;
            }
        }

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            new AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage("To ensure your reminders are delivered on time, please allow the app to set alarms and reminders.")
                .setPositiveButton("Go to Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
            return;
        }

        String title = binding.titleEditText.getText().toString();
        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, getString(R.string.title_required), Toast.LENGTH_SHORT).show();
            return;
        }

        int checkedTypeId = binding.typeRadioGroup.getCheckedRadioButtonId();
        if (checkedTypeId == -1) {
            Toast.makeText(this, getString(R.string.select_type_error), Toast.LENGTH_SHORT).show();
            return;
        }
        String type = checkedTypeId == binding.radioTask.getId() ? "TASK" : "EVENT";

        Long startDate = buildDateTime(binding.startDateEditText, binding.startTimeEditText);
        Long endDate = buildDateTime(binding.endDateEditText, binding.endTimeEditText);

        if ("TASK".equals(type)) {
            endDate = startDate;
        } else if (startDate != null && endDate == null) {
            endDate = startDate;
        } else if (startDate == null && endDate != null) {
            startDate = endDate;
        }

        int reminderSelection = binding.reminderSpinner.getSelectedItemPosition();
        String recurrenceValue = recurrenceValues[binding.recurrenceSpinner.getSelectedItemPosition()];
        int priorityValue = binding.prioritySpinner.getSelectedItemPosition();

        final Long finalStartDate = startDate;
        final Long finalEndDate = endDate;
        final String finalType = type;
        final Integer finalSelectedCategoryId = selectedCategoryId;

        executor.execute(() -> {
            if (currentEvent == null) {
                currentEvent = new Event();
            }
            currentEvent.title = title;
            currentEvent.startDate = finalStartDate;
            currentEvent.endDate = finalEndDate;
            currentEvent.location = binding.locationEditText.getText().toString();
            currentEvent.notes = binding.notesEditText.getText().toString();
            currentEvent.reminder = reminderSelection;
            currentEvent.type = finalType;
            currentEvent.categoryId = finalSelectedCategoryId;
            currentEvent.recurrence = recurrenceValue;
            // Recurrence end is optional; default to open-ended so recurring instances show in future.
            currentEvent.recurrenceEndDate = null;
            currentEvent.priority = priorityValue;

            long eventId;
            if (currentEvent.id == 0) {
                eventId = db.eventDao().insert(currentEvent);
            } else {
                eventId = currentEvent.id;
                db.eventDao().update(currentEvent);
            }

            if (finalStartDate != null) {
                scheduleNotification((int) eventId, title, finalStartDate, finalEndDate, reminderSelection);
            }

            runOnUiThread(() -> {
                Toast.makeText(AddEventActivity.this, getString(R.string.event_saved), Toast.LENGTH_SHORT).show();
                setResult(Activity.RESULT_OK);
                finish();
            });
        });
    }

    private Long buildDateTime(EditText dateField, EditText timeField) {
        String dateText = dateField.getText().toString();
        String timeText = timeField.getText().toString();
        if (TextUtils.isEmpty(dateText) && TextUtils.isEmpty(timeText)) {
            return null;
        }
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (!TextUtils.isEmpty(dateText)) {
            try {
                Date parsedDate = dateFormat.parse(dateText);
                cal.setTime(parsedDate);
            } catch (ParseException e) {
                // ignore bad date
            }
        }
        if (!TextUtils.isEmpty(timeText)) {
            try {
                Date parsedTime = timeFormat.parse(timeText);
                Calendar tCal = Calendar.getInstance();
                tCal.setTime(parsedTime);
                cal.set(Calendar.HOUR_OF_DAY, tCal.get(Calendar.HOUR_OF_DAY));
                cal.set(Calendar.MINUTE, tCal.get(Calendar.MINUTE));
            } catch (ParseException e) {
                // ignore bad time
            }
        } else {
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
        }
        return cal.getTimeInMillis();
    }

    private void scheduleNotification(int eventId, String eventTitle, long startTime, long endTime, int reminderSelection) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("eventId", eventId);
        intent.putExtra("eventTitle", eventTitle);
        intent.putExtra("startTime", startTime);
        intent.putExtra("endTime", endTime);

        long reminderTime = getReminderTime(startTime, reminderSelection);

        if (reminderTime > 0) {
            PendingIntent pendingIntent = PendingIntent.getBroadcast(this, eventId, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent);
        }
    }

    private long getReminderTime(long eventTime, int reminderSelection) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(eventTime);
        switch (reminderSelection) {
            case 1: // 5 minutes before
                cal.add(Calendar.MINUTE, -5);
                break;
            case 2: // 15 minutes before
                cal.add(Calendar.MINUTE, -15);
                break;
            case 3: // 30 minutes before
                cal.add(Calendar.MINUTE, -30);
                break;
            case 4: // 1 hour before
                cal.add(Calendar.HOUR_OF_DAY, -1);
                break;
            case 5: // 1 day before
                cal.add(Calendar.DAY_OF_YEAR, -1);
                break;
            default: // No reminder
                return 0;
        }
        return cal.getTimeInMillis();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupTypeSelector() {
        binding.radioEvent.setChecked(true);
        binding.typeRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == binding.radioTask.getId()) {
                binding.endDateEditText.setText("");
                binding.endDateLayout.setEnabled(false);
                binding.endDateLayout.setVisibility(View.GONE);
            } else {
                binding.endDateLayout.setVisibility(View.VISIBLE);
                binding.endDateLayout.setEnabled(true);
            }
        });
    }

    private void setupCategorySpinner() {
        categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.categorySpinner.setAdapter(categoryAdapter);
        binding.categorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedCategoryId = null;
                } else if (position - 1 < categories.size()) {
                    selectedCategoryId = categories.get(position - 1).id;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCategoryId = null;
            }
        });
        loadCategories();
    }

    private void loadCategories() {
        executor.execute(() -> {
            List<Category> all = db.categoryDao().getAll();
            runOnUiThread(() -> {
                categories.clear();
                categories.addAll(all);
                categoryAdapter.clear();
                categoryAdapter.add("No category");
                for (Category category : categories) {
                    categoryAdapter.add(category.name);
                }
                categoryAdapter.notifyDataSetChanged();
                setCategorySelection();
            });
        });
    }

    private void setCategorySelection() {
        if (selectedCategoryId == null) {
            binding.categorySpinner.setSelection(0);
            return;
        }
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).id == selectedCategoryId) {
                binding.categorySpinner.setSelection(i + 1);
                return;
            }
        }
        binding.categorySpinner.setSelection(0);
    }

    private Long parseDate(EditText editText) {
        String text = editText.getText().toString();
        if (TextUtils.isEmpty(text)) {
            return null;
        }
        try {
            return dateTimeFormat.parse(text).getTime();
        } catch (ParseException e) {
            try {
                return dateFormat.parse(text).getTime();
            } catch (ParseException ex) {
                return null;
            }
        }
    }

    private void applyPrefillType(String prefillType) {
        if ("TASK".equalsIgnoreCase(prefillType)) {
            binding.radioTask.setChecked(true);
        } else if ("EVENT".equalsIgnoreCase(prefillType)) {
            binding.radioEvent.setChecked(true);
        }
    }

    private int recurrenceIndex(String value) {
        if (value == null) return 0;
        for (int i = 0; i < recurrenceValues.length; i++) {
            if (recurrenceValues[i].equalsIgnoreCase(value)) return i;
        }
        return 0;
    }
}
