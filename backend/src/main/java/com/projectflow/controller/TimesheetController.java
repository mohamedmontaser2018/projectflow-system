package com.projectflow.controller;

import com.projectflow.dto.TimesheetLineRequest;
import com.projectflow.entity.TimesheetLine;
import com.projectflow.security.SecurityUser;
import com.projectflow.service.TimesheetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/timesheets")
@RequiredArgsConstructor
public class TimesheetController {

    private final TimesheetService timesheetService;

    public record LineResponse(Long id, Long taskId, java.time.LocalDate workDate, BigDecimal hours, String notes) {}

    @PostMapping("/lines")
    @PreAuthorize("hasAuthority('TIMESHEET_SUBMIT')")
    @ResponseStatus(HttpStatus.CREATED)
    public LineResponse submitLine(@AuthenticationPrincipal SecurityUser principal,
                                    @Valid @RequestBody TimesheetLineRequest request) {
        TimesheetLine line = timesheetService.submitLine(principal.getUserId(), request);
        return new LineResponse(line.getId(), line.getTask().getId(), line.getTimesheet().getWorkDate(),
                line.getHours(), line.getNotes());
    }
}
