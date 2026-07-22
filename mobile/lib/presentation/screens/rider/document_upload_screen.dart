import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/utils/image_compressor.dart';
import '../../../data/models/document.dart';
import '../../../data/services/rider_service.dart';

class DocumentUploadScreen extends StatefulWidget {
  const DocumentUploadScreen({super.key});

  @override
  State<DocumentUploadScreen> createState() => _DocumentUploadScreenState();
}

class _DocumentUploadScreenState extends State<DocumentUploadScreen> {
  final _riderService = RiderService();
  final _picker = ImagePicker();

  // Existing uploads, keyed by type — populated on load so already-uploaded
  // docs show their real status instead of an empty picker.
  Map<String, DocumentUploadResponse> _uploaded = {};
  bool _loadingExisting = true;

  // Local state per type while a new file is picked/compressing/uploading
  final Map<String, File?> _pendingFiles = {};
  final Map<String, double> _uploadProgress = {};
  final Map<String, bool> _uploading = {};
  final Map<String, bool> _compressing = {};

  @override
  void initState() {
    super.initState();
    _loadExisting();
  }

  Future<void> _loadExisting() async {
    try {
      final docs = await _riderService.getDocuments();
      if (!mounted) return;
      setState(() {
        _uploaded = {for (final d in docs) d.documentType: d};
        _loadingExisting = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() => _loadingExisting = false);
    }
  }

  Future<void> _pickImage(SafeRideDocumentType type, ImageSource source) async {
    final picked = await _picker.pickImage(source: source, imageQuality: 90);
    if (picked == null) return;

    setState(() => _compressing[type.apiValue] = true);
    final compressed = await ImageCompressor.compress(File(picked.path));
    if (!mounted) return;
    setState(() {
      _pendingFiles[type.apiValue] = compressed;
      _compressing[type.apiValue] = false;
    });
  }

  Future<void> _upload(SafeRideDocumentType type) async {
    final file = _pendingFiles[type.apiValue];
    if (file == null) return;

    setState(() {
      _uploading[type.apiValue] = true;
      _uploadProgress[type.apiValue] = 0;
    });

    try {
      final result = await _riderService.uploadDocument(
        type: type,
        file: file,
        onProgress: (p) {
          if (!mounted) return;
          setState(() => _uploadProgress[type.apiValue] = p);
        },
      );
      if (!mounted) return;
      setState(() {
        _uploaded[type.apiValue] = result;
        _pendingFiles[type.apiValue] = null;
        _uploading[type.apiValue] = false;
      });
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('${type.displayName} uploaded — pending review.')),
      );
    } on RiderServiceException catch (e) {
      if (!mounted) return;
      setState(() => _uploading[type.apiValue] = false);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message), backgroundColor: AppColors.error),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.surfaceContainerLow,
      appBar: AppBar(
        title: const Text('Upload Documents'),
        backgroundColor: Colors.white,
        foregroundColor: AppColors.primary,
        elevation: 0,
      ),
      body: _loadingExisting
          ? const Center(child: CircularProgressIndicator())
          : ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Container(
            padding: const EdgeInsets.all(12),
            margin: const EdgeInsets.only(bottom: 16),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              border: Border(left: BorderSide(color: AppColors.primary, width: 4)),
            ),
            child: const Text(
              'Please provide clear photos of your official documents. '
                  'Ensure all text is legible and edges are visible.',
              style: TextStyle(fontSize: 13, color: AppColors.onSurfaceVariant),
            ),
          ),
          for (final type in SafeRideDocumentType.values)
            Padding(
              padding: const EdgeInsets.only(bottom: 12),
              child: _DocumentCard(
                type: type,
                existing: _uploaded[type.apiValue],
                pendingFile: _pendingFiles[type.apiValue],
                isCompressing: _compressing[type.apiValue] ?? false,
                isUploading: _uploading[type.apiValue] ?? false,
                progress: _uploadProgress[type.apiValue] ?? 0,
                onPickCamera: () => _pickImage(type, ImageSource.camera),
                onPickGallery: () => _pickImage(type, ImageSource.gallery),
                onUpload: () => _upload(type),
              ),
            ),
        ],
      ),
    );
  }
}

class _DocumentCard extends StatelessWidget {
  final SafeRideDocumentType type;
  final DocumentUploadResponse? existing;
  final File? pendingFile;
  final bool isCompressing;
  final bool isUploading;
  final double progress;
  final VoidCallback onPickCamera;
  final VoidCallback onPickGallery;
  final VoidCallback onUpload;

  const _DocumentCard({
    required this.type,
    required this.existing,
    required this.pendingFile,
    required this.isCompressing,
    required this.isUploading,
    required this.progress,
    required this.onPickCamera,
    required this.onPickGallery,
    required this.onUpload,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppColors.outlineVariant.withOpacity(0.3)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: AppColors.primary.withOpacity(0.1),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: const Icon(Icons.badge_outlined, color: AppColors.primary),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Text(type.displayName, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
              ),
              if (existing != null) _StatusBadge(status: existing!.status),
            ],
          ),
          const SizedBox(height: 12),

          // Preview: existing upload takes priority display over a pending
          // re-pick, since re-picking replaces it only once uploaded again.
          if (pendingFile != null)
            ClipRRect(
              borderRadius: BorderRadius.circular(8),
              child: Image.file(pendingFile!, height: 140, width: double.infinity, fit: BoxFit.cover),
            )
          else if (existing != null)
            Container(
              height: 60,
              alignment: Alignment.centerLeft,
              child: Row(
                children: [
                  const Icon(Icons.insert_drive_file_outlined, color: AppColors.outline),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(existing!.originalFileName, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 13)),
                  ),
                ],
              ),
            ),

          if (isCompressing) const Padding(
            padding: EdgeInsets.symmetric(vertical: 8),
            child: Row(children: [SizedBox(width: 16, height: 16, child: CircularProgressIndicator(strokeWidth: 2)), SizedBox(width: 8), Text('Compressing...', style: TextStyle(fontSize: 12))]),
          ),

          if (isUploading) Padding(
            padding: const EdgeInsets.symmetric(vertical: 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                LinearProgressIndicator(value: progress, backgroundColor: AppColors.outlineVariant),
                const SizedBox(height: 4),
                Text('${(progress * 100).toStringAsFixed(0)}%', style: const TextStyle(fontSize: 11, color: AppColors.outline)),
              ],
            ),
          ),

          const SizedBox(height: 12),
          Row(
            children: [
              if (!isUploading && !isCompressing) ...[
                Expanded(
                  child: OutlinedButton.icon(
                    onPressed: onPickCamera,
                    icon: const Icon(Icons.camera_alt_outlined, size: 18),
                    label: const Text('Camera'),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: OutlinedButton.icon(
                    onPressed: onPickGallery,
                    icon: const Icon(Icons.photo_library_outlined, size: 18),
                    label: const Text('Gallery'),
                  ),
                ),
              ],
            ],
          ),
          if (pendingFile != null && !isUploading && !isCompressing)
            Padding(
              padding: const EdgeInsets.only(top: 8),
              child: SizedBox(
                width: double.infinity,
                child: ElevatedButton.icon(
                  onPressed: onUpload,
                  icon: const Icon(Icons.upload, size: 18),
                  label: Text(existing != null ? 'Re-upload' : 'Upload'),
                  style: ElevatedButton.styleFrom(backgroundColor: AppColors.primary, foregroundColor: Colors.white),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _StatusBadge extends StatelessWidget {
  final String status;
  const _StatusBadge({required this.status});

  @override
  Widget build(BuildContext context) {
    final (color, icon) = switch (status) {
      'APPROVED' => (Colors.green, Icons.check_circle),
      'REJECTED' => (AppColors.error, Icons.cancel),
      _ => (Colors.orange, Icons.hourglass_top), // PENDING
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(color: color.withOpacity(0.1), borderRadius: BorderRadius.circular(12)),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 12, color: color),
          const SizedBox(width: 4),
          Text(status, style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: color)),
        ],
      ),
    );
  }
}