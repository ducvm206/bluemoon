package com.ducvm.backend.service;

import java.util.Map;
import java.util.UUID;

public interface DashboardService {
    Map<String, Object> getManagerDashboard(UUID managerUserId);

    Map<String, Object> getResidentDashboard(UUID residentUserId);
}
