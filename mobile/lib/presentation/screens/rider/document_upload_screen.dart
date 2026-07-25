import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:file_picker/file_picker.dart';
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

  Map<String, DocumentUploadResponse> _uploaded = {};
  bool _loadingExisting = true;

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

  /// PDFs are not compressed - ImageCompressor only handles image formats,
  /// and the backend already accepts application/pdf directly
  /// (FileStorageService.ALLOWED_TYPES), so the picked file goes straight
  /// into the pending slot.
  Future<void> _pickPdf(SafeRideDocumentType type) async {
    final result = await FilePicker.pickFiles(
      type: FileType.custom,
      allowedExtensions: ['pdf'],
    );
    if (result == null || result.files.single.path == null) return;

    if (!mounted) return;
    setState(() {
      _pendingFiles[type.apiValue] = File(result.files.single.path!);
    });
  }

  Future<void> _showSourceSheet(SafeRideDocumentType type) async {
    await showModalBottomSheet(
      context: context,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) => SafeArea(
        child: Wrap(
          children: [
            ListTile(
              leading: const Icon(Icons.camera_alt_outlined, color: AppColors.primary),
              title: const Text('Take a photo'),
              onTap: () {
                Navigator.of(context).pop();
                _pickImage(type, ImageSource.camera);
              },
            ),
            ListTile(
              leading: const Icon(Icons.photo_library_outlined, color: AppColors.primary),
              title: const Text('Choose from gallery'),
              onTap: () {
                Navigator.of(context).pop();
                _pickImage(type, ImageSource.gallery);
              },
            ),
            ListTile(
              leading: const Icon(Icons.picture_as_pdf_outlined, color: AppColors.primary),
              title: const Text('Choose a PDF file'),
              onTap: () {
                Navigator.of(context).pop();
                _pickPdf(type);
              },
            ),
          ],
        ),
      ),
    );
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
        SnackBar(content: Text('${type.displayName} uploaded - pending review.')),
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
        title: const Text('My Documents'),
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
              'Please provide clear photos or PDF scans of your official documents. '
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
                onPickSource: () => _showSourceSheet(type),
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
  final VoidCallback onPickSource;
  final VoidCallback onUpload;

  const _DocumentCard({
    required this.type,
    required this.existing,
    required this.pendingFile,
    required this.isCompressing,
    required this.isUploading,
    required this.progress,
    required this.onPickSource,
    required this.onUpload,
  });

  bool get _pendingIsPdf => pendingFile != null && pendingFile!.path.toLowerCase().endsWith('.pdf');

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppColors.outlineVariant.withValues(alpha: 0.3)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: AppColors.primary.withValues(alpha: 0.1),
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

          if (pendingFile != null && !_pendingIsPdf)
            ClipRRect(
              borderRadius: BorderRadius.circular(8),
              child: Image.file(pendingFile!, height: 140, width: double.infinity, fit: BoxFit.cover),
            )
          else if (pendingFile != null && _pendingIsPdf)
            Container(
              height: 60,
              alignment: Alignment.centerLeft,
              child: Row(
                children: [
                  const Icon(Icons.picture_as_pdf, color: AppColors.error),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      pendingFile!.path.split('/').last,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontSize: 13),
                    ),
                  ),
                ],
              ),
            )
          else if (existing != null)
              Container(
                height: 60,
                alignment: Alignment.centerLeft,
                child: Row(
                  children: [
                    Icon(
                      existing!.originalFileName.toLowerCase().endsWith('.pdf')
                          ? Icons.picture_as_pdf
                          : Icons.insert_drive_file_outlined,
                      color: existing!.originalFileName.toLowerCase().endsWith('.pdf')
                          ? AppColors.error
                          : AppColors.outline,
                    ),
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
          if (!isUploading && !isCompressing)
            SizedBox(
              width: double.infinity,
              child: OutlinedButton.icon(
                onPressed: onPickSource,
                icon: const Icon(Icons.add_a_photo_outlined, size: 18),
                label: Text(existing != null ? 'Replace Document' : 'Add Document'),
              ),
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
      _ => (Colors.orange, Icons.hourglass_top),
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(color: color.withValues(alpha: 0.1), borderRadius: BorderRadius.circular(12)),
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