import { useState } from "react";
import Login from "./pages/Login";

function App() {
  const [currentPage, setCurrentPage] = useState("login");

  return (
    <>
      {currentPage === "login" && (
        <Login onNavigate={setCurrentPage} />
      )}
    </>
  );
}

export default App;