package com.freshman.checkin.service;

public interface MaterialStatusFlowService {

    void refreshCheckinStatusForMaterials(Long studentId, Long operatorId);
}
