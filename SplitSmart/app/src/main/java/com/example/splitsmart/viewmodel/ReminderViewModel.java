package com.example.splitsmart.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.splitsmart.ExpenseUtils;
import com.example.splitsmart.model.PaymentReminder;
import com.example.splitsmart.repository.SplitSmartRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Sends payment reminders from the balances screen.
public class ReminderViewModel extends ViewModel {

    private final SplitSmartRepository repository = new SplitSmartRepository();
    private final MutableLiveData<PaymentReminder> sentReminder = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> sending = new MutableLiveData<>(false);

    public MutableLiveData<PaymentReminder> getSentReminder() { return sentReminder; }
    public MutableLiveData<String> getError() { return error; }
    public MutableLiveData<Boolean> isSending() { return sending; }

    public void sendReminder(String auth, long groupId, long recipientId) {
        if (Boolean.TRUE.equals(sending.getValue())) return;
        sending.setValue(true);
        error.setValue(null);
        repository.sendReminder(auth, groupId, recipientId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<PaymentReminder> call,
                                   Response<PaymentReminder> response) {
                sending.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    sentReminder.setValue(response.body());
                } else {
                    error.setValue(ExpenseUtils.errorMessage(
                            response, "Could not send the reminder"));
                }
            }

            @Override
            public void onFailure(Call<PaymentReminder> call, Throwable throwable) {
                sending.setValue(false);
                error.setValue("Cannot connect to the server.");
            }
        });
    }

    // Called after the screen shows the result so it is not shown twice.
    public void clearResult() {
        sentReminder.setValue(null);
        error.setValue(null);
    }
}
