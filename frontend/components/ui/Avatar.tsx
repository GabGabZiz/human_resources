// Avatar is like a nametag with a photo — falls back to initials if no photo
interface AvatarProps {
  src?: string;
  name: string;
  size?: "sm" | "md" | "lg";
}

const sizeMap = {
  sm: "w-7 h-7 text-xs",
  md: "w-9 h-9 text-sm",
  lg: "w-12 h-12 text-base",
};

function getInitials(name: string) {
  return name
    .split(" ")
    .slice(0, 2)
    .map((n) => n[0])
    .join("")
    .toUpperCase();
}

export default function Avatar({ src, name, size = "md" }: AvatarProps) {
  return (
    <div className={`relative rounded-full overflow-hidden flex-shrink-0 ${sizeMap[size]}`}>
      {src ? (
        // eslint-disable-next-line @next/next/no-img-element
        <img src={src} alt={name} className="w-full h-full object-cover" />
      ) : (
        <div className="w-full h-full bg-[var(--ucb-purple)] flex items-center justify-center">
          <span className="text-white font-semibold">{getInitials(name)}</span>
        </div>
      )}
    </div>
  );
}
