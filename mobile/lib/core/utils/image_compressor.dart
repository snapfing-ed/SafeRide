import 'dart:io';
import 'package:flutter_image_compress/flutter_image_compress.dart';
import 'package:path_provider/path_provider.dart';

class ImageCompressor {
  /// Compresses to ~70% quality, capped at 1600px on the long edge —
  /// keeps document text legible while cutting typical phone-camera
  /// file sizes (8-12MB) down to a few hundred KB before upload.
  static Future<File> compress(File original) async {
    final dir = await getTemporaryDirectory();
    final targetPath =
        '${dir.path}/compressed_${DateTime.now().millisecondsSinceEpoch}.jpg';

    final result = await FlutterImageCompress.compressAndGetFile(
      original.path,
      targetPath,
      quality: 70,
      minWidth: 1600,
      minHeight: 1600,
      format: CompressFormat.jpeg,
    );

    // Fall back to the original if compression fails for any reason
    // (e.g. an already-tiny image) rather than blocking the upload.
    return result != null ? File(result.path) : original;
  }
}

