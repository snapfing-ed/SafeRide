interface HeroBackdropProps {
  source: string;
  alt: string;
  className: string;
}

export default function HeroBackdrop({ source, alt, className }: HeroBackdropProps) {
  const isVideo = /\.(mp4|webm|ogg)(?:[?#].*)?$/i.test(source);

  return (
    <div className={className} role="img" aria-label={alt}>
      {isVideo ? (
        <video className="hero-backdrop__media" src={source} autoPlay muted loop playsInline aria-hidden="true" />
      ) : (
        <img className="hero-backdrop__media" src={source} alt="" aria-hidden="true" />
      )}
    </div>
  );
}
