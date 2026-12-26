const SIZE_CLASSES = {
  sm: 'h-4 w-4 border-2',
  md: 'h-6 w-6 border-2',
  lg: 'h-10 w-10 border-[3px]',
};

export default function LoadingSpinner({ size = 'md', label = 'Loading...', decorative = false }) {
  const sizeClass = SIZE_CLASSES[size] || SIZE_CLASSES.md;
  const spinner = (
    <span
      aria-hidden="true"
      className={`${sizeClass} animate-spin rounded-full border-slate-300 border-t-indigo-600`}
    />
  );

  if (decorative) {
    return spinner;
  }

  return (
    <span
      role="status"
      aria-live="polite"
      className="inline-flex items-center gap-2 text-slate-600"
    >
      {spinner}
      <span className="sr-only">{label}</span>
    </span>
  );
}
