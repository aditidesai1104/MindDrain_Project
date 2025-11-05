package com.example.minddrain;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainViewModel extends AndroidViewModel {

    private final com.example.minddrain.UsageRepository usageRepo;
    private final com.example.minddrain.BlockRules rules;

    public final MutableLiveData<List<UsageRepository.DayUsage>> _week;

    {
        _week = new MutableLiveData<>();
    }

    public LiveData<List<UsageRepository.DayUsage>> week = _week;

    private final MutableLiveData<Map<String, Long>> _today = new MutableLiveData<>();
    public LiveData<Map<String, Long>> today = _today;

    public MainViewModel(@NonNull Application app) {
        super(app);
        usageRepo = new UsageRepository(app);
        rules = BlockRules.getInstance(app);
    }

    public void load() {
        _week.postValue(usageRepo.getLast7DaysUsage());
        _today.postValue(usageRepo.getTodayPerApp());
    }

    public Set<String> getBlocklist() { return rules.getBlocklist(); }
    public void setBlocklist(Set<String> pkgs) { rules.setBlocklist(pkgs); }

    public void setSchedule(int startMinutes, int endMinutes) { rules.setSchedule(startMinutes, endMinutes); }
}
