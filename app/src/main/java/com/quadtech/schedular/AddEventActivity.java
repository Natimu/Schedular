package com.quadtech.schedular;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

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
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import com.quadtech.schedular.databinding.ActivityAddEventBinding;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEventBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        db = AppDatabase.getDatabase(getApplicationContext());

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.reminder_options, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.reminderSpinner.setAdapter(adapter);

        long selectedDate = getIntent().getLongExtra("selectedDate", -1);
        int eventId = getIntent().getIntExtra("eventId", -1);

        if (eventId != -1) {
            loadEvent(eventId);
        } else if (selectedDate != -1) {
            binding.startDateEditText.setText(dateFormat.format(new Date(selectedDate)));
        }

        binding.startDateEditText.setOnClickListener(v -> showDateTimePicker(binding.startDateEditText));
        binding.endDateEditText.setOnClickListener(v -> showDateTimePicker(binding.endDateEditText));

        binding.saveButton.setOnClickListener(v -> saveEvent());
    }

    private void showDateTimePicker(final EditText editText) {
        final Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendar.set(year, month, dayOfMonth);
            new TimePickerDialog(this, (view1, hourOfDay, minute) -> {
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                calendar.set(Calendar.MINUTE, minute);
                editText.setText(dateTimeFormat.format(calendar.getTime()));
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void loadEvent(int eventId) {
        executor.execute(() -> {
            currentEvent = db.eventDao().getEventById(eventId);
            runOnUiThread(() -> {
                if (currentEvent != null) {
                    binding.titleEditText.setText(currentEvent.title);
                    binding.startDateEditText.setText(dateTimeFormat.format(new Date(currentEvent.startDate)));
                    binding.endDateEditText.setText(dateTimeFormat.format(new Date(currentEvent.endDate)));
                    binding.locationEditText.setText(currentEvent.location);
                    binding.notesEditText.setText(currentEvent.notes);
                    binding.reminderSpinner.setSelection(currentEvent.reminder);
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
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        long startDate, endDate;
        try {
            startDate = dateTimeFormat.parse(binding.startDateEditText.getText().toString()).getTime();
            endDate = dateTimeFormat.parse(binding.endDateEditText.getText().toString()).getTime();
        } catch (ParseException e) {
            Toast.makeText(this, "Invalid date/time format. Please select a date and time.", Toast.LENGTH_SHORT).show();
            return;
        }

        int reminderSelection = binding.reminderSpinner.getSelectedItemPosition();

        executor.execute(() -> {
            if (currentEvent == null) {
                currentEvent = new Event();
            }
            currentEvent.title = title;
            currentEvent.startDate = startDate;
            currentEvent.endDate = endDate;
            currentEvent.location = binding.locationEditText.getText().toString();
            currentEvent.notes = binding.notesEditText.getText().toString();
            currentEvent.reminder = reminderSelection;

            long eventId;
            if (currentEvent.id == 0) {
                eventId = db.eventDao().insert(currentEvent);
            } else {
                eventId = currentEvent.id;
                db.eventDao().update(currentEvent);
            }

            scheduleNotification((int) eventId, title, startDate, endDate, reminderSelection);

            runOnUiThread(() -> {
                Toast.makeText(AddEventActivity.this, "Event Saved", Toast.LENGTH_SHORT).show();
                setResult(Activity.RESULT_OK);
                finish();
            });
        });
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
}