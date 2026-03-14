import Link from "next/link";
import { redirect } from "next/navigation";

// Root of the app always redirects to the login page
export default function Home() {
  redirect("/auth/login");
}
