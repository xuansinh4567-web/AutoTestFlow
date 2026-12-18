package com.autotestflow.entity;

import com.autotestflow.entity.enums.LocatorType;
import com.autotestflow.entity.enums.StepAction;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "test_steps", indexes = @Index(name = "idx_step_case_order", columnList = "case_id, step_order"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TestStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private TestCase testCase;

    @Column(name = "step_order", nullable = false)
    private Integer stepOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StepAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "locator_type", length = 20)
    private LocatorType locatorType;

    @Column(name = "locator_value", length = 500)
    private String locatorValue;

    @Column(name = "input_value", length = 1000)
    private String inputValue;

    @Column(name = "expected_value", length = 1000)
    private String expectedValue;

    @Column(name = "timeout_ms")
    private Integer timeoutMs;
}
