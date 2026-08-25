import { useEffect, useState } from 'react';
import { Spin, Alert } from 'antd';
import { fetchDocumentBlobUrl } from '../ridersApi';

export function AuthenticatedImage({ fileUrl, alt }: { fileUrl: string; alt: string }) {
  const [blobUrl, setBlobUrl] = useState<string | null>(null);
  const [error, setError] = useState(false);

  useEffect(() => {
    let currentUrl: string | null = null;
    setError(false);
    setBlobUrl(null);

    fetchDocumentBlobUrl(fileUrl)
      .then((url) => {
        currentUrl = url;
        setBlobUrl(url);
      })
      .catch(() => setError(true));

    // Revoke the object URL on unmount / when fileUrl changes to avoid leaks
    return () => {
      if (currentUrl) URL.revokeObjectURL(currentUrl);
    };
  }, [fileUrl]);

  if (error) return <Alert type="error" message="Failed to load document" showIcon />;
  if (!blobUrl) return <Spin style={{ display: 'block', margin: '40px auto' }} />;

  return <img src={blobUrl} alt={alt} style={{ width: '100%', borderRadius: 8, objectFit: 'cover' }} />;
}
