import 'package:flutter/material.dart';
import '../../core/constants/api_constants.dart';
import '../../core/storage/token_storage.dart';

/// Displays an image stored on the backend at a given relative path
/// (e.g. "vehicles/abc123.jpg"), attaching the same auth headers the
/// rest of the app uses (JWT + API key) since GET /files/** requires
/// authentication.
class SecureNetworkImage extends StatelessWidget {
  final String relativePath;
  final double? width;
  final double? height;
  final BoxFit fit;

  const SecureNetworkImage({
    super.key,
    required this.relativePath,
    this.width,
    this.height,
    this.fit = BoxFit.cover,
  });

  @override
  Widget build(BuildContext context) {
    return FutureBuilder<String?>(
      future: TokenStorage.instance.getAccessToken(),
      builder: (context, snapshot) {
        if (!snapshot.hasData || snapshot.data == null) {
          return _placeholder();
        }
        final token = snapshot.data!;
        final url = '${ApiConstants.baseUrl}/files/$relativePath';

        return Image.network(
          url,
          width: width,
          height: height,
          fit: fit,
          headers: {
            'Authorization': 'Bearer $token',
            'X-Api-Key': ApiConstants.mobileApiKey,
          },
          loadingBuilder: (context, child, progress) {
            if (progress == null) return child;
            return _placeholder(loading: true);
          },
          errorBuilder: (context, error, stack) => _placeholder(),
        );
      },
    );
  }

  Widget _placeholder({bool loading = false}) {
    return Container(
      width: width,
      height: height,
      color: const Color(0xFFE5EEFF),
      child: Center(
        child: loading
            ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
            : const Icon(Icons.image_outlined, color: Color(0xFF6E7A70)),
      ),
    );
  }
}