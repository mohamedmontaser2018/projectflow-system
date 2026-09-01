import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/app_theme.dart';
import '../providers/approvals_provider.dart';

class ApprovalsScreen extends ConsumerStatefulWidget {
  const ApprovalsScreen({super.key});

  @override
  ConsumerState<ApprovalsScreen> createState() => _ApprovalsScreenState();
}

class _ApprovalsScreenState extends ConsumerState<ApprovalsScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      ref.read(approvalsProvider.notifier).loadApprovals();
    });
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(approvalsProvider);
    final notifier = ref.read(approvalsProvider.notifier);

    return Scaffold(
      appBar: AppBar(title: const Text('Approvals')),
      body: _buildBody(state, notifier),
    );
  }

  Widget _buildBody(ApprovalsState state, ApprovalsNotifier notifier) {
    if (state.isLoading && state.approvals.isEmpty) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.errorMessage != null && state.approvals.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(state.errorMessage!, textAlign: TextAlign.center),
              const SizedBox(height: 12),
              ElevatedButton(
                onPressed: notifier.loadApprovals,
                child: const Text('Retry'),
              ),
            ],
          ),
        ),
      );
    }
    final pending = state.pending;
    if (pending.isEmpty) {
      return const Center(child: Text('No approvals pending.'));
    }
    return RefreshIndicator(
      onRefresh: notifier.loadApprovals,
      child: ListView.separated(
        padding: const EdgeInsets.all(12),
        itemCount: pending.length,
        separatorBuilder: (_, __) => const SizedBox(height: 8),
        itemBuilder: (context, index) {
          final approval = pending[index];
          final isResponding = state.respondingIds.contains(approval.id);
          return Card(
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(approval.title, style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 4),
                  Text('Requested by ${approval.requestedBy} • ${approval.type}'),
                  const SizedBox(height: 8),
                  if (isResponding)
                    const Align(
                      alignment: Alignment.centerRight,
                      child: CircularProgressIndicator(),
                    )
                  else
                    Row(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        TextButton(
                          onPressed: () => notifier.respond(
                            approvalId: approval.id,
                            approve: false,
                          ),
                          style: TextButton.styleFrom(foregroundColor: AppTheme.danger),
                          child: const Text('Reject'),
                        ),
                        const SizedBox(width: 8),
                        ElevatedButton(
                          onPressed: () => notifier.respond(
                            approvalId: approval.id,
                            approve: true,
                          ),
                          child: const Text('Approve'),
                        ),
                      ],
                    ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }
}
