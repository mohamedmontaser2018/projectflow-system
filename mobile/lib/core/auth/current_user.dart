/// The signed-in user, as returned by the backend's auth endpoint.
class CurrentUser {
  final String id;
  final String name;
  final String email;
  final String role;

  const CurrentUser({
    required this.id,
    required this.name,
    required this.email,
    required this.role,
  });

  factory CurrentUser.fromJson(Map<String, dynamic> json) {
    return CurrentUser(
      id: json['id'].toString(),
      name: json['name'] as String? ?? '',
      email: json['email'] as String? ?? '',
      role: json['role'] as String? ?? 'MEMBER',
    );
  }
}
