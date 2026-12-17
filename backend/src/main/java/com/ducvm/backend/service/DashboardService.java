package com.ducvm.backend.service;

import com.ducvm.backend.dto.response.DashboardResponses;
import java.util.UUID;

public interface DashboardService {
    DashboardResponses.Manager getManagerDashboard(UUID managerUserId);

    DashboardResponses.Resident getResidentDashboard(UUID residentUserId);
}
