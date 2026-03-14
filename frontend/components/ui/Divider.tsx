// Divider renders the  — o —  separator seen in the auth mockups
// Analogy: it's the "or" junction sign on a highway — you can go either way
interface DividerProps {
  label?: string;
}

export default function Divider({ label = "o" }: DividerProps) {
  return (
    <div className="flex items-center gap-3 w-full">
      <div className="flex-1 h-px bg-gray-200" />
      <span className="text-xs text-gray-400 font-medium">— {label} —</span>
      <div className="flex-1 h-px bg-gray-200" />
    </div>
  );
}
