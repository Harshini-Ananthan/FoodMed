package com.example.foodmed.entity;

import com.example.foodmed.dto.IngredientAnalysis;
import com.example.foodmed.dto.IngredientAnalysis.Match;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "scan_history", indexes = @Index(name = "idx_scan_owner_date", columnList = "user_id, scanned_at, id"))
public class ScanRecord {
    public enum Source { MANUAL, OCR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 5000)
    private String ingredients;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private IngredientAnalysis.Status status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Source source;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<Match> matches;

    @Column(nullable = false, length = 800)
    private String warning;

    @Column(name = "scanned_at", nullable = false)
    private Instant scannedAt;

    protected ScanRecord() {}

    public ScanRecord(User user, IngredientAnalysis analysis, Source source) {
        this.user = user;
        this.ingredients = analysis.ingredients();
        this.status = analysis.status();
        this.source = source;
        this.matches = List.copyOf(analysis.matches());
        this.warning = analysis.warning();
        this.scannedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getIngredients() { return ingredients; }
    public IngredientAnalysis.Status getStatus() { return status; }
    public Source getSource() { return source; }
    public List<Match> getMatches() { return matches; }
    public String getWarning() { return warning; }
    public Instant getScannedAt() { return scannedAt; }
}
