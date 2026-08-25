class RiderDashboardStats {
  final int totalRides;
  final double todayEarnings;

  RiderDashboardStats({
    required this.totalRides,
    required this.todayEarnings,
  });

  factory RiderDashboardStats.fromJson(Map<String, dynamic> json) => RiderDashboardStats(
    totalRides: (json['totalRides'] as num).toInt(),
    todayEarnings: (json['todayEarnings'] as num).toDouble(),
  );
}
