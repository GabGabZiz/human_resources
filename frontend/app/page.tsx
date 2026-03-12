import Link from "next/link";
import { redirect } from "next/navigation";

export default function Page1() {
  return (
    <main className="min-h-screen p-8">
      <h1 className="text-3xl font-bold">Page 1</h1>
      <p className="mt-3">Simple navigation demo.</p>
      <nav className="mt-6 flex gap-3">
        <Link className="rounded border px-4 py-2" href="/folder/page2">
          Go to Page 2
        </Link>
        <Link className="rounded border px-4 py-2" href="/folder/page3">
          Go to Page 3
        </Link>
      </nav>
    </main>
  );
}
