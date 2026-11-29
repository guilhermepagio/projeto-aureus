import React, { useEffect } from 'react';
import { useAuthStore } from '../../store/authStore';
import { useNavigate, useSearchParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import { API_ENDPOINTS } from '../../services/apiEndpoints';
const Login: React.FC = () => {
    const { isAuthenticated, isLoading } = useAuthStore();
    const navigate = useNavigate();
    const [searchParams, setSearchParams] = useSearchParams();

    useEffect(() => {
        if (!isLoading && isAuthenticated) {
            navigate('/');
        }
    }, [isAuthenticated, isLoading, navigate]);

    useEffect(() => {
        if (searchParams.get('error')) {
            toast.error('Autorização falhou ou foi cancelada.');
            const nextParams = new URLSearchParams(searchParams);
            nextParams.delete('error');
            setSearchParams(nextParams, { replace: true });
        }
    }, [searchParams, setSearchParams]);

    const handleLogin = () => {
        window.location.href = API_ENDPOINTS.OAUTH2.GOOGLE_LOGIN;
    };

    if (isLoading) {
        return <div className="flex justify-center items-center min-h-screen text-primary">Carregando...</div>;
    }

    return (
        <div className="flex justify-center items-center min-h-screen bg-[#f5f5f5]">
            <div className="bg-surface p-8 rounded-md shadow-md text-center w-full max-w-[400px]">
                <h1 className="text-primary text-[2rem] mb-2">Aureus</h1>
                <p className="text-[#666666] mb-8">Acesse sua conta para continuar</p>
                <button className="flex items-center justify-center gap-3 bg-primary text-white border-none rounded-sm px-6 py-3 text-base cursor-pointer w-full transition-colors duration-200 ease-in-out hover:bg-secondary hover:text-[#333333] focus-visible:ring-2 focus-visible:ring-primary focus-visible:outline-none" onClick={handleLogin}>
                    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 48 48" className="w-5 h-5 fill-current">
                        <path d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.7 17.74 9.5 24 9.5z"/>
                        <path d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"/>
                        <path d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"/>
                        <path d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"/>
                    </svg>
                    Entrar com Google
                </button>
            </div>
        </div>
    );
};

export default Login;
