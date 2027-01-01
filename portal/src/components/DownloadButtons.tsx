import { config } from '../config';

export default function DownloadButtons() {
  const { playStoreUrl, apkUrl } = config;

  if (!playStoreUrl && !apkUrl) {
    return <p className="pill">Android app coming soon</p>;
  }

  return (
    <div className="actions">
      {playStoreUrl && (
        <a className="btn btn--primary" href={playStoreUrl} rel="noopener noreferrer">
          Get it on Google Play
        </a>
      )}
      {apkUrl && (
        <a className="btn btn--ghost" href={apkUrl} rel="noopener noreferrer" download>
          Download the Mobile Application
        </a>
      )}
    </div>
  );
}