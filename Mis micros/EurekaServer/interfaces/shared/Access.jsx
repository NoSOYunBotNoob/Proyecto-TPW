import React,{createContext,useContext} from 'react';
import {accessFromToken} from './access.mjs';
const Context=createContext(accessFromToken(''));
export const useAccess=()=>useContext(Context);
export function AccessProvider({token,children}){return <Context.Provider value={accessFromToken(token)}>{children}</Context.Provider>}
