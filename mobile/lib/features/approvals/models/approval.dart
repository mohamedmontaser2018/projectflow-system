enum ApprovalStatus { pending, approved, rejected }

ApprovalStatus approvalStatusFromString(String raw) {
  switch (raw.toUpperCase()) {
    case 'APPROVED':
      return ApprovalStatus.approved;
    case 'REJECTED':
      return ApprovalStatus.rejected;
    default:
      return ApprovalStatus.pending;
  }
}

/// An item awaiting the current user's sign-off (e.g. a timesheet
/// submission or a task completion requiring approval).
class Approval {
  final String id;
  final String title;
  final String requestedBy;
  final String type;
  final ApprovalStatus status;
  final DateTime? requestedAt;

  const Approval({
    required this.id,
    required this.title,
    required this.requestedBy,
    required this.type,
    required this.status,
    this.requestedAt,
  });

  factory Approval.fromJson(Map<String, dynamic> json) {
    return Approval(
      id: json['id'].toString(),
      title: json['title'] as String? ?? '',
      requestedBy: json['requestedBy'] as String? ?? '',
      type: json['type'] as String? ?? 'GENERAL',
      status: approvalStatusFromString(json['status'] as String? ?? 'PENDING'),
      requestedAt: json['requestedAt'] != null
          ? DateTime.tryParse(json['requestedAt'] as String)
          : null,
    );
  }

  Approval copyWith({ApprovalStatus? status}) {
    return Approval(
      id: id,
      title: title,
      requestedBy: requestedBy,
      type: type,
      status: status ?? this.status,
      requestedAt: requestedAt,
    );
  }
}
