package com.example.foodmed.service;

import com.example.foodmed.dto.IngredientAnalysis;
import com.example.foodmed.dto.PageResult;
import com.example.foodmed.dto.ScanDtos.Detail;
import com.example.foodmed.dto.ScanDtos.Summary;
import com.example.foodmed.entity.ScanRecord;
import com.example.foodmed.entity.ScanRecord.Source;
import com.example.foodmed.repository.ScanRecordRepository;
import com.example.foodmed.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ScanHistoryService {
    private final ScanRecordRepository scans;
    private final UserRepository users;

    public ScanHistoryService(ScanRecordRepository scans, UserRepository users) {
        this.scans = scans;
        this.users = users;
    }

    public IngredientAnalysis saveCompleted(long userId, IngredientAnalysis analysis, Source source) {
        if (analysis.status() == IngredientAnalysis.Status.UNABLE_TO_DETERMINE) {
            return analysis;
        }
        var scan = scans.save(new ScanRecord(users.getReferenceById(userId), analysis, source));
        return new IngredientAnalysis(analysis.status(), analysis.ingredients(), analysis.matches(), analysis.warning(), scan.getId());
    }

    public PageResult<Summary> list(long userId, int page, int size) {
        var paging = PageResult.request(page, size, Sort.by(Sort.Direction.DESC, "scannedAt", "id"));
        return PageResult.from(scans.findByUserId(userId, paging).map(scan -> {
            String text = scan.getIngredients().strip().replaceAll("(?U)\\s+", " ");
            int end = text.offsetByCodePoints(0, Math.min(140, text.codePointCount(0, text.length())));
            String preview = end < text.length() ? text.substring(0, end) + "…" : text;
            return new Summary(scan.getId(), preview, scan.getStatus(), scan.getSource(), scan.getScannedAt());
        }));
    }

    public Detail get(long userId, long id) {
        var scan = scans.findByIdAndUserId(id, userId).orElseThrow(this::missing);
        return new Detail(scan.getId(), scan.getIngredients(), scan.getStatus(), scan.getSource(),
                scan.getMatches(), scan.getWarning(), scan.getScannedAt());
    }

    @Transactional
    public void delete(long userId, long id) {
        if (scans.deleteOwned(id, userId) == 0) {
            throw missing();
        }
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Scan was not found.");
    }
}
