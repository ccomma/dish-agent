package com.example.dish.control.memory.user.service;

import com.example.dish.control.memory.user.model.*;

public interface UserMemoryService {
    UserProfileResult getProfile(UserProfileQuery query);
    UserProfileResult upsertProfile(UserProfileUpsertRequest request);
    UserSessionSummaryResult listSessionSummaries(UserSessionSummaryQuery query);
    UserSessionSummaryResult upsertSessionSummary(UserSessionSummaryUpsertRequest request);
    UserMemoryDeleteResult deleteUserMemory(UserMemoryDeleteRequest request);
}
