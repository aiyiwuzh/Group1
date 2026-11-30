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
}
