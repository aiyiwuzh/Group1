package com.example.splitsmart.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.splitsmart.ExpenseUtils;
import com.example.splitsmart.model.PaymentReminder;
import com.example.splitsmart.repository.SplitSmartRepository;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Loads reminders addressed to the signed-in user. */
public class ReceivedRemindersViewModel extends ViewModel {

    private final SplitSmartRepository repository = new SplitSmartRepository();
    private final MutableLiveData<List<PaymentReminder>> reminders = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    public MutableLiveData<List<PaymentReminder>> getReminders() { return reminders; }
    public MutableLiveData<String> getError() { return error; }
    public MutableLiveData<Boolean> isLoading() { return loading; }

    public void load(String auth) {
        loading.setValue(true);
        error.setValue(null);
        repository.getReceivedReminders(auth).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<PaymentReminder>> call,
                                   Response<List<PaymentReminder>> response) {
                loading.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    reminders.setValue(response.body());
                } else {
                    error.setValue(ExpenseUtils.errorMessage(
                            response, "Could not load received reminders"));
                }
            }

            @Override
            public void onFailure(Call<List<PaymentReminder>> call, Throwable throwable) {
                loading.setValue(false);
                error.setValue("Cannot connect to the server. Check your connection and try again.");
            }
        });
    }

    // PB-04: marks one reminder read or unread, then swaps in the server's copy.
    public void setRead(String auth, long reminderId, boolean read) {
        error.setValue(null);
        repository.setReminderRead(auth, reminderId, read).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<PaymentReminder> call,
                                   Response<PaymentReminder> response) {
                if (response.isSuccessful() && response.body() != null) {
                    reminders.setValue(replaceReminder(reminders.getValue(), response.body()));
                } else {
                    error.setValue(ExpenseUtils.errorMessage(
                            response, "Could not update the reminder"));
                    // Re-render so the card's button is usable again.
                    reminders.setValue(reminders.getValue());
                }
            }

            @Override
            public void onFailure(Call<PaymentReminder> call, Throwable throwable) {
                error.setValue("Cannot connect to the server. Check your connection and try again.");
                reminders.setValue(reminders.getValue());
            }
        });
    }

    // Returns a new list with the reminder that has the same id replaced,
    // keeping the order (newest first) the server gave.
    static List<PaymentReminder> replaceReminder(
            List<PaymentReminder> current, PaymentReminder updated) {
        List<PaymentReminder> result = new ArrayList<>();
        if (current == null) return result;
        for (PaymentReminder reminder : current) {
            boolean same = reminder.getId() != null && reminder.getId().equals(updated.getId());
            result.add(same ? updated : reminder);
        }
        return result;
    }
}
